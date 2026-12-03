package com.base.socket.server;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Set;

public class SocketServer3 {
    static void main() throws IOException {
        ServerSocketChannel server = ServerSocketChannel.open();
        server.configureBlocking(false);
        server.socket().bind(new InetSocketAddress(7000));

        Selector selector = Selector.open();
        // 注册连接事件，事件选择器会监听serversocket上的连接事件
        server.register(selector, SelectionKey.OP_ACCEPT);

        while (true){
            int selected = selector.select();
            if (selected==0){
                continue;
            }

            Set<SelectionKey> selectionKeys = selector.selectedKeys();
            Iterator<SelectionKey> iterator = selectionKeys.iterator();
            while (iterator.hasNext()){
                SelectionKey selectionKey = iterator.next();

                // 有连接事件到来
                if (selectionKey.isAcceptable()){
                    ServerSocketChannel serverSocketChannel = (ServerSocketChannel)selectionKey.channel();
                    SocketChannel clientSocket = serverSocketChannel.accept();
                    clientSocket.configureBlocking(false);

                    // 注册客户端的读时间，将客户端读事件添加到事件监听器中，这样后面就可以监听到读事件了
                    clientSocket.register(selector,SelectionKey.OP_READ);
                }else if (selectionKey.isReadable()){
                    SocketChannel client = (SocketChannel) selectionKey.channel();
                    ByteBuffer buffer = ByteBuffer.allocate(1024);
                    int read = client.read(buffer);
                    if (read>0){
                        // read的时候相当于把缓冲区的指针移动到了读取的为止，这里是为了翻转过来方便程序拿到读取的数据
                         buffer.flip();
                        System.out.println("收到数据："+new String(buffer.array(),0,read,StandardCharsets.UTF_8));

                        selectionKey.attach(ByteBuffer.wrap("hello client".getBytes(StandardCharsets.UTF_8)));
                        selectionKey.interestOps(SelectionKey.OP_WRITE);
                    }else if (read<0){
                        // 客户端断开
                        client.close();
                    }
                }else if (selectionKey.isWritable()){
                    SocketChannel client = (SocketChannel) selectionKey.channel();
                    ByteBuffer buffer = (ByteBuffer) selectionKey.attachment();
                    client.write(buffer);

                    if (!buffer.hasRemaining()){
                        selectionKey.attach(null);
                        selectionKey.interestOps(SelectionKey.OP_READ);
                    }
                }
                iterator.remove();
            }
        }

    }
}
