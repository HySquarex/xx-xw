package com.base.socket.server;

import com.base.socket.server.RedisBefore6SocketServer.Client;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/**
 * 演示 Redis 6 开启多线程读写后的核心网络处理流程，监听 8002 端口。
 * <p>
 * 相当于选择 io-threads 4、io-threads-do-reads yes；Redis 6 默认不开启多线程读。
 * 主线程收集连接，分批读并解析首条命令，等待全部读完后由主线程执行命令，再分批写响应。
 * 主线程也是 I/O 参与者，负责第 0 组连接，并非只负责分发和执行命令。
 * 批量写未发送完的响应注册可写事件，后续可写回调由主线程继续发送，对应 Redis 6 的 sendReplyToClient。
 * <p>
 * 两个示例共用 {@link RedisBefore6SocketServer.Client} 的连接缓冲和命令实现，便于只比较调度方式。
 * 使用换行结束的 PING、SET key value、GET key 命令，响应为普通文本，不兼容 redis-cli 的 RESP 协议。
 * <p>
 * shortcut: 用固定线程池和 Future.get 表达 Redis 专用 I/O 线程与完成计数屏障；研究线程唤醒机制时再对照源码。
 * shortcut: 始终启用多线程批处理，省略 Redis 的低负载单线程回退；比较调度开销时再加入阈值。
 *
 * @see <a href="https://github.com/redis/redis/blob/6.0.20/src/networking.c">Redis 6.0 的 networking.c</a>
 */
public class Redis6SocketServer {
    // 包含主线程：第 0 组由主线程处理，其余 3 组由 I/O 工作线程处理。
    private static final int IO_THREAD_COUNT = 4;

    /**
     * 启动主线程事件循环，按读批次、命令执行、写批次三个阶段处理客户端。
     *
     * @param args 未使用的启动参数
     * @throws IOException 服务端监听或接收连接失败时抛出
     * @throws ExecutionException I/O 批次出现未被连接自身处理的异常时抛出
     */
    public static void main(String[] args) throws IOException, ExecutionException {
        try (ServerSocketChannel server = ServerSocketChannel.open();
             Selector selector = Selector.open()) {
            server.bind(new InetSocketAddress(8002));
            server.configureBlocking(false);
            server.register(selector, SelectionKey.OP_ACCEPT);

            // HashMap 只由主线程访问，工作线程不执行命令，也不接触数据库。
            Map<String, String> database = new HashMap<>();
            System.out.println("Redis 6 多线程 I/O 示例已启动：8002，主线程 + 3 个 I/O 工作线程");
            try (ExecutorService ioThreads = Executors.newFixedThreadPool(
                    IO_THREAD_COUNT - 1, Thread.ofPlatform().name("redis6-io-", 1).factory())) {
                while (!Thread.currentThread().isInterrupted()) {
                    selector.select();
                    List<Client> pendingReads = new ArrayList<>();
                    Set<Client> pendingWrites = new LinkedHashSet<>();
                    List<Client> readyClients = new ArrayList<>();
                    Iterator<SelectionKey> iterator = selector.selectedKeys().iterator();
                    while (iterator.hasNext()) {
                        SelectionKey key = iterator.next();
                        iterator.remove();
                        if (!key.isValid()) {
                            continue;
                        }
                        if (key.isAcceptable()) {
                            RedisBefore6SocketServer.acceptClient(server, selector);
                            continue;
                        }

                        Client client = (Client) key.attachment();
                        readyClients.add(client);
                        // 同一个连接可能同时可读可写，两个分支都要处理；真正的读批次稍后才启动。
                        if (key.isReadable()) {
                            pendingReads.add(client);
                        }
                        if (key.isWritable()) {
                            // 这是前一批没写完的响应；Redis 6 的可写事件回调也由主线程继续发送。
                            client.writeReplies();
                        }
                    }

                    // 对应 clients_pending_read：事件回调先收集连接，不为每个连接单独提交一个任务。
                    handleIoBatch(pendingReads, Client::readRequest, "读", ioThreads);

                    // 读批次已经完成，主线程才接管输入缓冲，执行首条及剩余完整命令并生成响应。
                    for (Client client : pendingReads) {
                        client.executeCommands(database);
                        if (client.hasReplies()) {
                            pendingWrites.add(client);
                        }
                    }

                    // 新响应直接尝试写出，无需先等待 OP_WRITE；只有没写完的连接才继续关注可写事件。
                    handleIoBatch(new ArrayList<>(pendingWrites), Client::writeReplies, "写", ioThreads);
                    for (Client client : readyClients) {
                        client.updateInterestOps();
                    }
                    // 所有 I/O 任务都已完成才进入下一次 select，因此这里不需要跨线程 wakeup 或 interestOps(0)。
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                // 线程池先等待本轮任务结束，再关闭连接，避免清理与 I/O 并发操作同一缓冲区。
                RedisBefore6SocketServer.closeClients(selector);
            }
        }
    }

    /**
     * 将一批连接轮询分组，主线程参与处理，并等待所有工作线程完成当前阶段。
     *
     * @param clients 本阶段需要读或写的连接，同一连接在列表中只出现一次
     * @param operation 当前阶段的连接读取或写出动作
     * @param phase 用于日志说明当前是读批次还是写批次
     * @param ioThreads 处理第 1 到第 3 组连接的固定工作线程池
     * @throws InterruptedException 主线程等待工作线程时被中断
     * @throws ExecutionException 工作线程执行批次出现未处理异常
     */
    private static void handleIoBatch(List<Client> clients, Consumer<Client> operation,
                                      String phase, ExecutorService ioThreads)
            throws InterruptedException, ExecutionException {
        if (clients.isEmpty()) {
            return;
        }

        List<List<Client>> batches = new ArrayList<>();
        for (int index = 0; index < IO_THREAD_COUNT; index++) {
            batches.add(new ArrayList<>());
        }
        for (int index = 0; index < clients.size(); index++) {
            batches.get(index % IO_THREAD_COUNT).add(clients.get(index));
        }
        System.out.printf("[%s] %s批次：连接数=%d，各组连接数=%s（第 0 组由主线程处理）%n",
                Thread.currentThread().getName(), phase, clients.size(), batches.stream().map(List::size).toList());

        List<Future<?>> futures = new ArrayList<>();
        for (int index = 1; index < IO_THREAD_COUNT; index++) {
            List<Client> batch = batches.get(index);
            if (!batch.isEmpty()) {
                // 每组一个任务，一个任务内依次处理多个连接，连接不会永久绑定到某个线程。
                futures.add(ioThreads.submit(() -> {
                    for (Client client : batch) {
                        operation.accept(client);
                    }
                }));
            }
        }
        for (Client client : batches.getFirst()) {
            operation.accept(client);
        }
        for (Future<?> future : futures) {
            // 完成屏障：既保证本阶段全部结束，也保证主线程能看到工作线程写入的缓冲和状态。
            future.get();
        }
    }
}
