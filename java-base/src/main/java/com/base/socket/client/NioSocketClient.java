package com.base.socket.client;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Set;

public class NioSocketClient {
    static void main() throws IOException {
        Selector selector = Selector.open();
        SocketChannel socketChannel = SocketChannel.open();
        socketChannel.configureBlocking(false);
        socketChannel.connect(new InetSocketAddress(7000));
        socketChannel.register(selector, SelectionKey.OP_CONNECT|SelectionKey.OP_READ);
        while (true){
            int selected = selector.select();
            if (selected<=0){
                continue;
            }
            Set<SelectionKey> keys = selector.selectedKeys();
            Iterator<SelectionKey> iterator = keys.iterator();
            while (iterator.hasNext()){
                SelectionKey key = iterator.next();
                if (key.isConnectable()) {
                    if (socketChannel.finishConnect()){
                        key.interestOps(key.interestOps() & ~SelectionKey.OP_CONNECT);
                    }
                }else if (key.isReadable()){

                    ByteBuffer buffer = ByteBuffer.allocate(32);
                    int readLen = socketChannel.read(buffer);
                    if (readLen!=-1){
                        System.out.println("客户端响应:"+new String(buffer.array(),0,readLen,StandardCharsets.UTF_8));
                        key.interestOps(SelectionKey.OP_WRITE);
                    }else{
                        System.out.println("连接已断开");
                    }
                } else if (key.isWritable()) {
                    int writeLen = socketChannel.write(ByteBuffer.wrap("hello I am client".getBytes(StandardCharsets.UTF_8)));
                    if (writeLen==-1){
                        System.out.println("连接已断开");
                    }else{
                        key.interestOps(key.interestOps() & ~SelectionKey.OP_WRITE);
                    }

                }
            }
        }
    }
}
