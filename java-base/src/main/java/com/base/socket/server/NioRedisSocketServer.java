package com.base.socket.server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.CancelledKeyException;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;

/**
 * 演示 Selector 服务端的线程分工：工作线程读写，主线程模拟执行命令。
 * <p>
 * 监听 8000 端口。这个示例把一次 read 当成一条请求，不处理 TCP 拆包和粘包。
 */
public class NioRedisSocketServer {
    /**
     * 启动服务端事件循环。
     *
     * @param args 未使用的启动参数
     * @throws IOException 服务端初始化或 Selector 监听失败时抛出
     */
    public static void main(String[] args) throws IOException {
        try (ServerSocketChannel server = ServerSocketChannel.open();
             Selector selector = Selector.open()) {
            server.bind(new InetSocketAddress(8000));
            server.configureBlocking(false);
            server.register(selector, SelectionKey.OP_ACCEPT);

            ExecutorService executorService = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
            Map<FutureTask<String>, SelectionKey> executeMap = new ConcurrentHashMap<>();
            try {
                while (true) {
                    selector.select();
                    Set<SelectionKey> selectionKeys = selector.selectedKeys();
                    Iterator<SelectionKey> iterator = selectionKeys.iterator();
                    while (iterator.hasNext()) {
                        SelectionKey key = iterator.next();
                        iterator.remove();

                        if (!key.isValid()) {
                            continue;
                        }

                        if (key.isAcceptable()) {
                            ServerSocketChannel serverSocketChannel = (ServerSocketChannel) key.channel();
                            SocketChannel clientChannel = serverSocketChannel.accept();
                            if (clientChannel == null) {
                                continue;
                            }
                            clientChannel.configureBlocking(false);
                            clientChannel.register(selector, SelectionKey.OP_READ);
                            continue;
                        }

                        if (key.isReadable()) {
                            // 暂停当前连接的读事件，避免同一请求尚未处理完就重复提交读任务。
                            key.interestOps(0);
                            Callable<String> callTask = new Callable<>() {
                                /**
                                 * 从客户端读取一条演示请求。
                                 *
                                 * @return 请求内容；本次没有数据、连接关闭或读取失败时返回 null
                                 */
                                @Override
                                public String call() {
                                    SocketChannel clientChannel = (SocketChannel) key.channel();
                                    ByteBuffer buffer = ByteBuffer.allocate(1024);
                                    try {
                                        int readLength = clientChannel.read(buffer);
                                        if (readLength == -1) {
                                            // -1 表示客户端已关闭发送方向，这不是一条空命令。
                                            System.out.println("客户端关闭连接");
                                            closeClient(key);
                                            return null;
                                        }
                                        if (readLength == 0) {
                                            // 非阻塞 read 可能读到 0；恢复监听并跳过本次空读取。
                                            key.interestOps(SelectionKey.OP_READ);
                                            return null;
                                        }

                                        // shortcut: 一次 read 按一条演示请求处理；讲 TCP 消息边界时再加入协议分帧和连接缓冲。
                                        buffer.flip();
                                        String message = new String(buffer.array(), 0, readLength, StandardCharsets.UTF_8);
                                        System.out.println("收到客户端请求：" + message);
                                        return message;
                                    } catch (IOException e) {
                                        // 单连接读失败只关闭当前连接，避免它的异常结束整个服务循环。
                                        System.out.println("客户端读取失败：" + e.getMessage());
                                        closeClient(key);
                                        return null;
                                    }
                                }
                            };
                            FutureTask<String> futureTask = new FutureTask<>(callTask) {
                                /**
                                 * 读取任务完成后唤醒主线程处理结果。
                                 */
                                @Override
                                protected void done() {
                                    // Future 已完成后再唤醒，主线程醒来即可读取结果。
                                    selector.wakeup();
                                }
                            };
                            executeMap.put(futureTask, key);
                            executorService.execute(futureTask);
                            // 当前 key 的读事件已交给工作线程处理，本轮不再访问它的就绪状态。
                            continue;
                        }

                        if (key.isWritable()) {
                            // 暂停当前连接的写事件，避免一个响应被并发提交多个写任务。
                            key.interestOps(0);
                            executorService.execute(new Runnable() {
                                /**
                                 * 写出响应，并按剩余数据恢复下一次关注的事件。
                                 */
                                @Override
                                public void run() {
                                    SocketChannel clientChannel = (SocketChannel) key.channel();
                                    ByteBuffer resultBuffer = (ByteBuffer) key.attachment();
                                    try {
                                        clientChannel.write(resultBuffer);
                                        if (resultBuffer.hasRemaining()) {
                                            // 非阻塞写可能只写出一部分，保留 buffer 进度并等待下一次可写事件。
                                            key.interestOps(SelectionKey.OP_WRITE);
                                        } else {
                                            System.out.println("服务端响应：" + new String(resultBuffer.array(), StandardCharsets.UTF_8));
                                            key.attach(null);
                                            key.interestOps(SelectionKey.OP_READ);
                                        }
                                    } catch (IOException | CancelledKeyException e) {
                                        // 写失败或连接已取消时清理当前连接，避免它停留在暂停状态。
                                        System.out.println("客户端写入失败：" + e.getMessage());
                                        closeClient(key);
                                    } finally {
                                        // 工作线程改了关注事件后唤醒可能阻塞在 select 的主线程。
                                        selector.wakeup();
                                    }
                                }
                            });
                        }
                    }

                    Iterator<FutureTask<String>> mapIterator = executeMap.keySet().iterator();
                    while (mapIterator.hasNext()) {
                        FutureTask<String> futureTask = mapIterator.next();
                        if (!futureTask.isDone()) {
                            continue;
                        }

                        SelectionKey key = executeMap.get(futureTask);
                        mapIterator.remove();
                        String clientMessage;
                        try {
                            clientMessage = futureTask.get();
                        } catch (ExecutionException e) {
                            // 读取任务的意外异常也只影响对应客户端。
                            System.out.println("客户端请求处理失败：" + e.getCause().getMessage());
                            closeClient(key);
                            continue;
                        }
                        if (clientMessage == null) {
                            continue;
                        }

                        System.out.println("模拟 Redis 主线程执行命令，命令内容：" + clientMessage);
                        ByteBuffer serverResultBuffer = ByteBuffer.wrap("命令执行结果：aaa".getBytes(StandardCharsets.UTF_8));
                        key.attach(serverResultBuffer);
                        key.interestOps(SelectionKey.OP_WRITE);
                        // 主线程会继续进入 select，无需在这里唤醒自己。
                    }
                }
            } finally {
                executorService.shutdownNow();
                for (SelectionKey key : selector.keys()) {
                    if (key.channel() instanceof SocketChannel) {
                        closeClient(key);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    /**
     * 取消客户端通道的 Selector 注册并关闭通道。
     *
     * @param key 客户端通道对应的选择键
     */
    private static void closeClient(SelectionKey key) {
        key.cancel();
        try {
            key.channel().close();
        } catch (IOException e) {
            System.out.println("关闭客户端连接失败：" + e.getMessage());
        }
    }
}
