package com.base.socket.client;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
* 纯 NIO 没有 selector的代码演示
 */
public class NioSocketClient {

    static void main() throws IOException, InterruptedException {
        SocketChannel socket = SocketChannel.open();
        socket.configureBlocking(false);
        //发起连接；非阻塞模式下可能立即返回 false，表示连接尚未完成
        socket.connect(new InetSocketAddress(8000));
        // 	检查底层连接结果；成功时完成通道状态转换，让通道可以正常读写
        while (!socket.finishConnect()) {
            Thread.sleep(10);
        }
        System.out.println("连接成功");


        System.out.println(socket.isConnected());
        Scanner scanner = new Scanner(System.in);
        ByteBuffer buffer = ByteBuffer.allocate(1024);
        while (true){
            String next = scanner.next();
            socket.write(ByteBuffer.wrap(next.getBytes(StandardCharsets.UTF_8)));


            while(true){
                int read = socket.read(buffer);
                if (read>0){
                    buffer.flip();
                    System.out.println("服务端响应："+new String(buffer.array(),0,read,StandardCharsets.UTF_8));
                    break;
                }
            }
        }


    }
}
