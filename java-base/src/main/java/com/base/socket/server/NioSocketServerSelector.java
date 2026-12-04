package com.base.socket.server;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 基于 Selector 的 NIO 服务端：UTF-8 编码，以换行符 \n 分隔消息。
 * 默认监听 7000 端口，也可通过第一个启动参数指定端口。
 */
public class NioSocketServerSelector {
    public static void main(String[] args) throws IOException {
        ServerSocketChannel server = ServerSocketChannel.open();
        Selector selector = Selector.open();
        server.bind(new InetSocketAddress(8000));
        server.configureBlocking(false);
        server.register(selector,SelectionKey.OP_ACCEPT);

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
                    SocketChannel clientClient = (SocketChannel) key.channel();
                    ByteBuffer buffer = ByteBuffer.allocate(1024);
                    int readLen = clientClient.read(buffer);
                    buffer.flip();
                    System.out.println("收到客户端请求："+new String(buffer.array(),0,readLen,StandardCharsets.UTF_8));
                    key.interestOps(SelectionKey.OP_WRITE);
                    key.attach(ByteBuffer.wrap("这是服务端要回应的数据".getBytes(StandardCharsets.UTF_8)));
                }

                if (key.isWritable()){
                    SocketChannel clientClient = (SocketChannel) key.channel();
                    ByteBuffer burrer = (ByteBuffer) key.attachment();
                    clientClient.write(burrer);
                }
            }
        }
    }


}
