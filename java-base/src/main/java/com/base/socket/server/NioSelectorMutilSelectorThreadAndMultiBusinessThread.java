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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 基于 Selector 的 NIO 服务端(io 多路复用+NIO)
 * 主线程负责接受客户端连接，当IO就绪的时候分发给业务线程进行处理
 *
 * 默认监听 7000 端口，也可通过第一个启动参数指定端口。
 */
public class NioSelectorMutilSelectorThreadAndMultiBusinessThread {
    public static void main(String[] args) throws IOException {
        ServerSocketChannel server = ServerSocketChannel.open();
        Selector selector = Selector.open();
        server.bind(new InetSocketAddress(8000));
        server.configureBlocking(false);
        server.register(selector,SelectionKey.OP_ACCEPT);

        ExecutorService executorService = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
        List<BusinessHandler> businessHandlers = new ArrayList<>();
        // 先创建子线程，并让子线程跑起来，子线程也是死循环处理监听
        for (int i = 0; i < Runtime.getRuntime().availableProcessors(); i++) {
            BusinessHandler businessHandler = new BusinessHandler();
            businessHandlers.add(businessHandler);
            // 提交到线程池中让业务处理线程跑起来，这个线程跑起来之后会循环监听它里面注册的channel
            executorService.execute(businessHandler);
        }
        Integer sequence = 0;
        while(true){
            selector.select();
            Set<SelectionKey> selectionKeys = selector.selectedKeys();
            Iterator<SelectionKey> iterator = selectionKeys.iterator();

            while (iterator.hasNext()){
                SelectionKey key = iterator.next();
                iterator.remove();

                if (key.isAcceptable()){
                    ServerSocketChannel serverSocketChannel = (ServerSocketChannel) key.channel();
                    SocketChannel clientClient = serverSocketChannel.accept();
                    clientClient.configureBlocking(false);
                    sequence++;

                    // 添加到work线程的seletor的监听中去（也就是注册到了work 线程中的selector中），然后循环处理中的selector自然就能监听到了
                    businessHandlers.get(sequence% businessHandlers.size()).addChannel(clientClient);

                }



            }
        }
    }

    static class BusinessHandler implements Runnable{
        private ExecutorService executorService;
        private Selector selector;

        public BusinessHandler() throws IOException {
            executorService = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
            selector = Selector.open();
        }

        public void addChannel(SocketChannel socketChannel) throws IOException {
            socketChannel.configureBlocking(false);
            socketChannel.register(selector,SelectionKey.OP_READ);
            // 跨线程注册不会自动结束当前 select()，需唤醒监听线程使新连接参与下一轮选择。
            selector.wakeup();
        }

        @Override
        public void run() {
            try {
                while(true){
                    selector.select();
                    Set<SelectionKey> selectionKeys = selector.selectedKeys();
                    Iterator<SelectionKey> iterator = selectionKeys.iterator();
                    while (iterator.hasNext()){
                        SelectionKey key = iterator.next();
                        iterator.remove();

                        if (key.isAcceptable()){
                            ServerSocketChannel serverSocketChannel = (ServerSocketChannel) key.channel();
                            SocketChannel clientClient = serverSocketChannel.accept();
                            clientClient.configureBlocking(false);
                            clientClient.register(selector,SelectionKey.OP_READ);
                            continue;
                        }
                        if (key.isReadable()){
                            // 提交任务前暂停监听，避免业务线程尚未读走数据时重复派发同一连接。
                            key.interestOps(0);
                            executorService.submit(new Runnable() {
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
                            executorService.submit(new Runnable() {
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
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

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
