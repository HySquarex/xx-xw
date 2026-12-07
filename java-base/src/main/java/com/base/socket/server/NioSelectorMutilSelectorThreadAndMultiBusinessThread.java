package com.base.socket.server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Phaser;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Selector 的 NIO 服务端(io 多路复用+NIO)
 * 主线程接受连接，Worker 监听各自的 Selector，共享业务线程池处理就绪连接的读写。
 *
 * 监听 8000 端口，不处理拆包和粘包。
 */
public class NioSelectorMutilSelectorThreadAndMultiBusinessThread {
    /**
     * 启动服务并向可用 Worker 轮询分配连接，全部 Worker 退出后停止服务。
     *
     * @param args 未使用的启动参数
     * @throws IOException 服务端初始化、监听或接收连接失败时抛出
     */
    public static void main(String[] args) throws IOException {
        int workerCount = Runtime.getRuntime().availableProcessors();
        // 所有 Worker 共用业务线程池，最多排队 1024 个任务，超出容量时拒绝提交。

        try (ServerSocketChannel server = ServerSocketChannel.open();
             Selector selector = Selector.open();
             // 定义工作线程和业务处理线程
             ExecutorService businessExecutorService = new ThreadPoolExecutor(
                     workerCount, workerCount, 0L, TimeUnit.MILLISECONDS,
                     new ArrayBlockingQueue<>(1024), new ThreadPoolExecutor.AbortPolicy());
             ExecutorService workerExecutorService = Executors.newFixedThreadPool(workerCount)) {

            server.bind(new InetSocketAddress(8000));
            server.configureBlocking(false);
            server.register(selector, SelectionKey.OP_ACCEPT);

            List<BusinessHandler> businessHandlers = new ArrayList<>();
            try {
                // 小于线程数的时候创建工作线程
                for (int workerIndex = 0; workerIndex < workerCount; workerIndex++) {
                    BusinessHandler businessHandler = new BusinessHandler(selector, businessExecutorService);
                    businessHandlers.add(businessHandler);
                    workerExecutorService.execute(businessHandler);
                }

                int sequence = 0;
                while (!Thread.currentThread().isInterrupted()) {
                    // Worker 退出时会唤醒主 Selector，全部退出后不再等待或接收新连接
                    if (businessHandlers.stream().noneMatch(handler -> handler.running)) {
                        System.err.println("全部 Worker 已退出，停止接收连接");
                        break;
                    }
                    selector.select();
                    Iterator<SelectionKey> iterator = selector.selectedKeys().iterator();
                    while (iterator.hasNext()) {
                        SelectionKey key = iterator.next();
                        iterator.remove();
                        if (key.isAcceptable()) {
                            SocketChannel clientClient = server.accept();
                            if (clientClient == null) {
                                continue;
                            }
                            boolean registered = false;
                            try {
                                // 注册时再次确认 Worker 状态，已停止则继续尝试其他 Worker。
                                for (int attempt = 0; attempt < businessHandlers.size(); attempt++) {
                                    BusinessHandler businessHandler = businessHandlers.get(sequence);
                                    sequence = (sequence + 1) % businessHandlers.size();
                                    if (businessHandler.addChannel(clientClient)) {
                                        registered = true;
                                        break;
                                    }
                                }
                            } catch (IOException e) {
                                // 单个连接配置或注册失败只影响该连接，不能退出接收循环并停止全部 Worker。
                                System.err.println("初始化客户端连接失败，关闭连接：" + clientClient);
                                e.printStackTrace();
                            } finally {
                                // 尚未交给 Worker 的连接必须由接收线程负责关闭。
                                if (!registered) {
                                    try {
                                        clientClient.close();
                                    } catch (IOException e) {
                                        // 清理失败也只记录当前连接的异常，继续接收其他客户端。
                                        System.err.println("关闭未注册的客户端连接失败：" + clientClient);
                                        e.printStackTrace();
                                    }
                                }
                            }
                        }
                    }
                }
            } finally {
                // 先停止 Worker；资源按声明的逆序关闭，等 Worker 清理完成后再关闭共享业务线程池。
                for (BusinessHandler businessHandler : businessHandlers) {
                    businessHandler.stop();
                }
            }
        }
    }

    static class BusinessHandler implements Runnable{
        private final ExecutorService executorService;
        private final Selector selector;
        private final Selector acceptSelector;
        private final Phaser pendingTasks = new Phaser(1);
        private volatile boolean running = true;

        /**
         * 初始化 Worker 的监听资源，使用由主线程统一管理的共享业务线程池。
         *
         * @param acceptSelector 接收连接的主 Selector，用于通知 Worker 退出
         * @param executorService 所有 Worker 共用的业务线程池
         * @throws IOException 创建 Worker Selector 失败时抛出
         */
        public BusinessHandler(Selector acceptSelector, ExecutorService executorService) throws IOException {
            selector = Selector.open();
            this.executorService = executorService;
            this.acceptSelector = acceptSelector;
        }

        /**
         * 向仍在运行的 Worker 注册连接，与停止操作同步以避免清理后又注册新连接。
         *
         * @param socketChannel 待交给当前 Worker 的客户端通道
         * @return 注册成功返回 true，Worker 已停止时返回 false，由调用方继续分配或关闭
         * @throws IOException 配置或注册连接失败时抛出
         */
        public synchronized boolean addChannel(SocketChannel socketChannel) throws IOException {
            if (!running) {
                return false;
            }
            socketChannel.configureBlocking(false);
            socketChannel.register(selector,SelectionKey.OP_READ);
            // 跨线程注册不会自动结束当前 select()，需唤醒监听线程使新连接参与下一轮选择。
            selector.wakeup();
            return true;
        }

        /**
         * 监听就绪事件，退出时停止接收连接，等待所属业务任务结束后清理连接及 Selector。
         */
        @Override
        public void run() {
            try {
                while (running && !Thread.currentThread().isInterrupted()) {
                    selector.select();
                    Set<SelectionKey> selectionKeys = selector.selectedKeys();
                    Iterator<SelectionKey> iterator = selectionKeys.iterator();
                    while (iterator.hasNext()){
                        SelectionKey key = iterator.next();
                        iterator.remove();

                        // Worker 只注册已连接的 SocketChannel，接收新连接由主线程处理。
                        if (key.isReadable()){
                            // 提交任务前暂停监听，避免业务线程尚未读走数据时重复派发同一连接。
                            key.interestOps(0);
                            submitTask(key, new Runnable() {
                                /**
                                 * 读取请求并准备响应，读到流末尾时关闭本地连接。
                                 */
                                @Override
                                public void run() {
                                    SocketChannel clientClient = (SocketChannel) key.channel();
                                    ByteBuffer buffer = ByteBuffer.allocate(1024);
                                    int readLen = 0;
                                    try {
                                        readLen = clientClient.read(buffer);

                                        if (readLen == -1) {
                                            // 对端结束发送不会自动关闭本地通道，需主动关闭以释放连接资源。
                                            clientClient.close();
                                            // 关闭通道会取消注册，唤醒 Selector 使其及时移除已取消的 key。
                                            selector.wakeup();
                                            System.out.println("客户端发送已结束，已关闭本地连接");
                                            return;
                                        } else if (readLen == 0) {
                                            // 未读到数据时恢复读监听，不能让连接一直停留在暂停状态。
                                            key.interestOps(SelectionKey.OP_READ);
                                            selector.wakeup();
                                            return;
                                        }
                                    } catch (IOException e) {
                                        // 直接记录异常并关闭当前连接，避免异常被 Future 隐藏、连接一直暂停监听。
                                        System.err.println("读取客户端请求失败，关闭连接：" + clientClient);
                                        e.printStackTrace();
                                        closeClient(clientClient);
                                        return;
                                    }
                                    buffer.flip();
                                    System.out.println("收到客户端请求："+new String(buffer.array(),0,readLen,StandardCharsets.UTF_8));
                                    // 先保存响应再开启写监听，避免写任务取得尚未准备好的 attachment。
                                    key.attach(ByteBuffer.wrap("这是服务端要回应的数据".getBytes(StandardCharsets.UTF_8)));
                                    key.interestOps(SelectionKey.OP_WRITE);
                                    // 业务线程更新关注事件后，唤醒可能仍在按旧状态等待的监听线程。
                                    selector.wakeup();
                                }
                            });
                            continue;
                        }

                        if (key.isWritable()){
                            // 写任务独占当前响应缓冲区，避免重复派发后多个线程竞争修改 position。
                            key.interestOps(0);
                            submitTask(key, new Runnable() {
                                /**
                                 * 尝试发送当前响应，未写完时保留写监听，全部写完后恢复读监听。
                                 */
                                @Override
                                public void run() {
                                    SocketChannel clientClient = (SocketChannel) key.channel();
                                    ByteBuffer burrer = (ByteBuffer) key.attachment();
                                    try {
                                        clientClient.write(burrer);
                                        if (burrer.hasRemaining()) {
                                            // 非阻塞写可能只写入部分数据或返回 0，保留原缓冲区，等待下次可写后继续发送。
                                            key.interestOps(SelectionKey.OP_WRITE);
                                        } else {
                                            // 全部写完才释放响应并恢复读监听，避免持续可写导致空转。
                                            key.attach(null);
                                            key.interestOps(SelectionKey.OP_READ);
                                        }
                                        // 跨线程修改关注事件后主动唤醒，使监听线程使用更新后的状态。
                                        selector.wakeup();
                                    } catch (IOException e) {
                                        // 写入失败后清理当前连接，不能恢复监听或继续发送这个响应。
                                        System.err.println("写入客户端响应失败，关闭连接：" + clientClient);
                                        e.printStackTrace();
                                        closeClient(clientClient);
                                    }
                                }
                            });
                        }
                    }
                }
            } catch (IOException | RuntimeException e) {
                System.err.println("Worker 监听失败，停止当前 Worker 并清理连接");
                e.printStackTrace();
            } finally {
                stop();
                // Worker 自身作为一个参与方，只等待自己的任务结束，不关闭其他 Worker 仍在使用的线程池。
                pendingTasks.arriveAndAwaitAdvance();
                for (SelectionKey key : selector.keys()) {
                    if (key.channel() instanceof SocketChannel clientClient) {
                        closeClient(clientClient);
                    }
                }
                try {
                    // Selector.close() 不会关闭客户端通道，必须先逐个关闭连接。
                    selector.close();
                } catch (IOException e) {
                    System.err.println("关闭 Worker Selector 失败");
                    e.printStackTrace();
                }
                System.out.println("Worker 已退出，所属连接和 Selector 已清理");
            }

        }

        /**
         * 提交并跟踪当前 Worker 的业务任务，提交被拒绝时关闭对应连接。
         *
         * @param key 已暂停读写监听的客户端注册信息
         * @param task 待读取请求或写入响应的业务任务
         */
        private void submitTask(SelectionKey key, Runnable task) {
            pendingTasks.register();
            try {
                executorService.submit(() -> {
                    try {
                        task.run();
                    } finally {
                        pendingTasks.arriveAndDeregister();
                    }
                });
            } catch (RejectedExecutionException e) {
                pendingTasks.arriveAndDeregister();
                // 提交前已暂停监听，拒绝后必须关闭连接，不能让连接挂起或让异常终止整个 Worker。
                System.err.println("业务线程池已满或已关闭，拒绝任务并关闭连接：" + key.channel());
                closeClient((SocketChannel) key.channel());
            }
        }

        /**
         * 禁止注册新连接，并唤醒 Worker 和主线程以结束等待。
         */
        private synchronized void stop() {
            running = false;
            selector.wakeup();
            acceptSelector.wakeup();
        }

        /**
         * 关闭异常客户端连接，并通知 Selector 清理已取消的注册。
         *
         * @param clientClient 需要关闭的客户端通道
         */
        private void closeClient(SocketChannel clientClient) {
            try {
                clientClient.close();
            } catch (IOException e) {
                System.err.println("关闭客户端连接失败：" + clientClient);
                e.printStackTrace();
            } finally {
                // 关闭通道会取消注册，跨线程关闭后需唤醒 Selector，及时处理取消操作。
                selector.wakeup();
            }
        }
    }


}
