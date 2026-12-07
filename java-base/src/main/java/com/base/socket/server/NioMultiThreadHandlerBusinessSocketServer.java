package com.base.socket.server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 基于 Selector 的 NIO 服务端(io 多路复用+NIO)
 * 主线程负责接受客户端连接，当IO就绪的时候分发给业务线程进行处理
 * <p>
 * 监听 8000 端口，使用 UTF-8 编码，不处理拆包和粘包。
 */
public class NioMultiThreadHandlerBusinessSocketServer {
    /**
     * 启动服务，由主线程监听事件，线程池负责处理客户端读写。
     *
     * @param args 未使用的启动参数
     * @throws IOException 监听通道初始化或事件监听失败时抛出
     */
    public static void main(String[] args) throws IOException {

        try (ServerSocketChannel server = ServerSocketChannel.open();
             Selector selector = Selector.open();) {


            server.bind(new InetSocketAddress(8000));
            server.configureBlocking(false);
            server.register(selector, SelectionKey.OP_ACCEPT);


            // Java 21 的线程池关闭会等待任务结束，避免清理连接时工作线程仍在操作 key。
            try (ExecutorService executorService = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())) {
                // select() 被中断后会立即返回，检查中断标记才能退出而不是反复空转。
                while (!Thread.currentThread().isInterrupted()) {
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
                            SocketChannel clientClient = serverSocketChannel.accept();
                            // 非阻塞 accept() 可能没有取得连接，不能直接使用返回值。
                            if (clientClient == null) {
                                continue;
                            }
                            try {
                                clientClient.configureBlocking(false);
                                clientClient.register(selector, SelectionKey.OP_READ);
                            } catch (IOException e) {
                                // 新连接初始化失败只关闭该连接，不能影响监听通道和其他客户端。
                                e.printStackTrace();
                                closeClient(clientClient);
                            }
                            continue;
                        }

                        if (key.isReadable()) {
                            // 先暂停事件，避免任务尚未读走数据时，同一连接被反复提交给多个线程。
                            key.interestOps(0);
                            // 不需要任务返回值，使用 execute 避免异常被保存在未读取的 Future 中。
                            executorService.execute(new Runnable() {
                                /**
                                 * 读取当前连接的一次请求并准备响应。
                                 */
                                @Override
                                public void run() {
                                    SocketChannel clientClient = (SocketChannel) key.channel();
                                    // 多个任务可能并发读取不同连接，缓冲区必须由当前任务独占。
                                    ByteBuffer buffer = ByteBuffer.allocate(1024);
                                    try {
                                        int readLen = clientClient.read(buffer);
                                        // -1 表示对端发送方向已结束，本地通道仍需主动关闭。
                                        if (readLen == -1) {
                                            closeClient(clientClient);
                                            return;
                                        }
                                        // 暂时没有数据时恢复读事件，不能把空读取当成请求。
                                        if (readLen == 0) {
                                            key.interestOps(SelectionKey.OP_READ);
                                            return;
                                        }
                                        buffer.flip();
                                        System.out.println("收到客户端请求：" + new String(buffer.array(), 0, readLen, StandardCharsets.UTF_8));
                                        // 必须先保存响应，再开启写事件，避免写任务读到空 attachment。
                                        key.attach(ByteBuffer.wrap("这是服务端要回应的数据".getBytes(StandardCharsets.UTF_8)));
                                        key.interestOps(SelectionKey.OP_WRITE);
                                    } catch (IOException e) {
                                        // 单个客户端读失败只清理该连接，避免断连后继续触发事件。
                                        e.printStackTrace();
                                        closeClient(clientClient);
                                    } finally {
                                        // 跨线程修改关注事件不会自动唤醒当前 select()，必须主动通知主线程。
                                        selector.wakeup();
                                    }
                                }
                            });
                            continue;
                        }

                        if (key.isWritable()) {
                            // 写任务也必须独占连接，避免多个线程同时修改待发送缓冲区的 position。
                            key.interestOps(0);
                            executorService.execute(new Runnable() {
                                /**
                                 * 尝试写出当前响应，并根据发送进度恢复关注事件。
                                 */
                                @Override
                                public void run() {
                                    SocketChannel clientClient = (SocketChannel) key.channel();
                                    ByteBuffer writeBuffer = (ByteBuffer) key.attachment();
                                    try {
                                        // 非阻塞写可能返回 0，写一次后等待下次可写，不能在工作线程中忙循环。
                                        clientClient.write(writeBuffer);
                                        if (!writeBuffer.hasRemaining()) {
                                            System.out.println("服务端响应：" + new String(writeBuffer.array(), StandardCharsets.UTF_8));
                                            key.attach(null);
                                            // 写完后切回读事件，既避免持续可写导致空转，也允许接收下一条请求。
                                            key.interestOps(SelectionKey.OP_READ);
                                        } else {
                                            // 未写完时保留原缓冲区，下次从当前 position 继续发送。
                                            key.interestOps(SelectionKey.OP_WRITE);
                                        }
                                    } catch (IOException e) {
                                        e.printStackTrace();
                                        closeClient(clientClient);
                                    } finally {
                                        selector.wakeup();
                                    }
                                }
                            });
                        }
                    }
                }
            } finally {
                // 此时线程池任务已经结束；Selector.close() 不会代替我们关闭客户端通道。
                for (SelectionKey key : selector.keys()) {
                    if (key.channel() instanceof SocketChannel clientClient) {
                        closeClient(clientClient);
                    }
                }
            }
        }
    }

    /**
     * 关闭客户端连接，关闭通道时也会取消它在 Selector 上的注册。
     *
     * @param clientClient 需要关闭的客户端通道
     */
    private static void closeClient(SocketChannel clientClient) {
        try {
            clientClient.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
