package com.base.socket.server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.*;

/**
 * 基于 Selector 的 NIO 服务端(io 多路复用+NIO)
 * 主线程负责接受客户端连接，当IO就绪的时候分发给业务线程进行处理
 * <p>
 * 默认监听 7000 端口，也可通过第一个启动参数指定端口。
 */
public class NioRedisSocketServer {
    public static void main(String[] args) throws IOException {

        try (ServerSocketChannel server = ServerSocketChannel.open();
             Selector selector = Selector.open();) {


            server.bind(new InetSocketAddress(8000));
            server.configureBlocking(false);
            server.register(selector, SelectionKey.OP_ACCEPT);


            ExecutorService executorService = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

            Map<Future,SelectionKey> executeMap = new ConcurrentHashMap<>();

            while (true) {
                selector.select();
                Set<SelectionKey> selectionKeys = selector.selectedKeys();
                Iterator<SelectionKey> iterator = selectionKeys.iterator();
                while (iterator.hasNext()) {
                    SelectionKey key = iterator.next();
                    iterator.remove();

                    if (!key.isValid()){
                        continue;
                    }

                    if (key.isAcceptable()) {
                        ServerSocketChannel serverSocketChannel = (ServerSocketChannel) key.channel();
                        SocketChannel clientClient = serverSocketChannel.accept();
                        clientClient.configureBlocking(false);
                        clientClient.register(selector, SelectionKey.OP_READ);
                        continue;
                    }


                    if (key.isReadable()) {
                        Future<?> future = executorService.submit(new FutureTask(new Callable() {
                            public String call() {
                                SocketChannel clientClient = (SocketChannel) key.channel();
                                ByteBuffer buffer = ByteBuffer.allocate(1024);
                                int readLen = 0;
                                try {
                                    readLen = clientClient.read(buffer);
                                } catch (IOException e) {
                                    throw new RuntimeException(e);
                                }
                                buffer.flip();
                                String msg = new String(buffer.array(), 0, readLen, StandardCharsets.UTF_8);
                                System.out.println("收到客户端请求：" + msg);
                                key.interestOps(key.interestOps()|SelectionKey.OP_WRITE);
                                return msg;
                            }
                        }));
                        executeMap.put(future,key);

                    }



                }

                Iterator<Future> mapIterator = executeMap.keySet().iterator();
                while (mapIterator.hasNext()) {
                    Future future = mapIterator.next();
                    if (future.isDone()){
                        String clientMsg = (String)future.get();
                        System.out.println("模拟Redis主线程执行命令，命令内容："+clientMsg);
                        ByteBuffer serverResultBuffer = ByteBuffer.wrap("命令执行结果：aaa".getBytes(StandardCharsets.UTF_8));
                        SelectionKey key = executeMap.get(future);
                        if (key.isWritable()) {
                            executorService.submit(new Runnable() {
                                public void run() {
                                    SocketChannel clientClient = (SocketChannel) key.channel();
                                    while (serverResultBuffer.hasRemaining()) {
                                        try {
                                            clientClient.write(serverResultBuffer);
                                        } catch (IOException e) {
                                            throw new RuntimeException(e);
                                        }
                                    }

                                }
                            });
                        }
                    }
                }
            }
        } catch (ExecutionException e) {
            throw new RuntimeException(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }


}
