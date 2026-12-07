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
                            // 读写操作是异步线程进行的，可能还没有处理完这下一次就又监听到了，导致重复处理，所以这里需要暂停监听
                            key.interestOps(0);
                            executorService.submit(new Runnable() {
                                public void run() {
                                    SocketChannel clientClient = (SocketChannel) key.channel();
                                    ByteBuffer buffer = ByteBuffer.allocate(1024);
                                    int readLen = 0;
                                    try {
                                        readLen = clientClient.read(buffer);

                                        if (readLen == -1){
                                            System.out.println("客户端通道已关闭");
                                            return;
                                        }else if (readLen == 0){
                                            key.interestOps(SelectionKey.OP_READ);
                                            selector.wakeup();
                                            return;
                                        }
                                    } catch (IOException e) {
                                        throw new RuntimeException(e);
                                    }
                                    buffer.flip();
                                    System.out.println("收到客户端请求："+new String(buffer.array(),0,readLen,StandardCharsets.UTF_8));
                                    key.attach(ByteBuffer.wrap("这是服务端要回应的数据".getBytes(StandardCharsets.UTF_8)));
                                    key.interestOps(SelectionKey.OP_WRITE);
                                    selector.wakeup();
                                }
                            });
                            continue;
                        }

                        if (key.isWritable()){
                         // 读写操作是异步线程进行的，可能还没有处理完这下一次就又监听到了，导致重复处理，所以这里需要暂停监听
                            key.interestOps(0);
                            executorService.submit(new Runnable() {
                                public void run() {
                                    SocketChannel clientClient = (SocketChannel) key.channel();
                                    ByteBuffer burrer = (ByteBuffer) key.attachment();
                                    try {
                                        if (burrer.hasRemaining()){
                                            clientClient.write(burrer);
                                        }
                                        key.interestOps(SelectionKey.OP_READ);
                                        selector.wakeup();
                                    } catch (IOException e) {
                                        throw new RuntimeException(e);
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
    }


}
