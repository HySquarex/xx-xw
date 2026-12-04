package com.base.socket.server;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
    一个没有selector的NIO
 */
public class NioSocketServerWithoutSelect {


    public static void main(String[] args) throws IOException {
        ServerSocketChannel server = ServerSocketChannel.open();
        server.bind(new InetSocketAddress(8000));
        server.configureBlocking(false);
        List<SocketChannel> channels = new ArrayList<>();
        while(true){
            SocketChannel channel = server.accept();
            if (channel!=null){
                channels.add(channel);
                channel.configureBlocking(false);
                System.out.println("客户端连接成功");
            }
            for (SocketChannel socketChannel : channels) {

                ByteBuffer buffer = ByteBuffer.allocate(1024);
                // 客户端发送的数据不会超过1024个字节，那这里一定是可以一次读取完成的
                int read = socketChannel.read(buffer);
                if (read>0){
                    buffer.flip();
                    System.out.println("收到客户端请求："+new String(buffer.array(),0,read,StandardCharsets.UTF_8));
                    //写数据
                    socketChannel.write(ByteBuffer.wrap("服务端已经收到请求".getBytes(StandardCharsets.UTF_8)));
                }
            }

        }
    }
}
