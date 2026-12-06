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
 * 默认监听 7000 端口，也可通过第一个启动参数指定端口。
 */
public class NioMultiThreadHandlerBusinessSocketServer {
    public static void main(String[] args) throws IOException {

        try (ServerSocketChannel server = ServerSocketChannel.open();
             Selector selector = Selector.open();) {


            server.bind(new InetSocketAddress(8000));
            server.configureBlocking(false);
            server.register(selector, SelectionKey.OP_ACCEPT);


            ExecutorService executorService = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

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
                        executorService.submit(new Runnable() {
                            public void run() {
                                SocketChannel clientClient = (SocketChannel) key.channel();
                                ByteBuffer buffer = ByteBuffer.allocate(1024);
                                int readLen = 0;
                                try {
                                    readLen = clientClient.read(buffer);
                                } catch (IOException e) {
                                    throw new RuntimeException(e);
                                }
                                buffer.flip();
                                System.out.println("收到客户端请求：" + new String(buffer.array(), 0, readLen, StandardCharsets.UTF_8));
                                key.interestOps(SelectionKey.OP_WRITE);
                                key.attach(ByteBuffer.wrap("这是服务端要回应的数据".getBytes(StandardCharsets.UTF_8)));
                            }
                        });

                    }

                    if (key.isWritable()) {
                        executorService.submit(new Runnable() {
                            public void run() {
                                SocketChannel clientClient = (SocketChannel) key.channel();
                                ByteBuffer burrer = (ByteBuffer) key.attachment();

                                while (burrer.hasRemaining()) {
                                    try {
                                        clientClient.write(burrer);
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
    }


}
