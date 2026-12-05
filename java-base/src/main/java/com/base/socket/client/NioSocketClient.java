package com.base.socket.client;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * 使用NIO 无selector实现的一个客户端
 * 主要的逻辑： 向客户端发送数据，然后接受客户端响应，当前逻辑是先发送然后在接受，
 * 没有发送的时候是不能接收服务端影响的，发送完成之后也必须等服务端响应之后才能下一轮发送，
 * 可以优化，但不是重点
 */
public class NioSocketClient {

    static void main() throws IOException, InterruptedException {
        // 正常退出、连接异常或等待被中断时，自动释放通道和输入资源。
        try (SocketChannel socket = SocketChannel.open();
             Scanner scanner = new Scanner(System.in)) {

            socket.configureBlocking(false);
            // 发起连接时明确指定服务端地址，通配地址只用于服务端绑定。
            // 非阻塞模式下可能立即返回 false，表示连接尚未完成。
            socket.connect(new InetSocketAddress("127.0.0.1", 8000));
            // 	检查底层连接结果；成功时完成通道状态转换，让通道可以正常读写
            while (!socket.finishConnect()) {
                Thread.sleep(10);
            }
            System.out.println("连接成功");

            System.out.println(socket.isConnected());
            ByteBuffer buffer = ByteBuffer.allocate(1024);
            // 标准输入结束时退出，避免 next() 抛出异常，并释放连接。
            while (scanner.hasNext()){
                String next = scanner.next();
                ByteBuffer writeBuffer = ByteBuffer.wrap(next.getBytes(StandardCharsets.UTF_8));
                // 非阻塞 write() 可能只写入部分数据或返回 0，必须保留缓冲区直到写完。
                while (writeBuffer.hasRemaining()) {
                    if (socket.write(writeBuffer) == 0) {
                        Thread.sleep(10);
                    }
                }

                // 恢复 position=0、limit=capacity，避免下一轮受上次 flip() 的长度限制。
                buffer.clear();
                while(true){
                    int read = socket.read(buffer);
                    if (read == -1) {
                        // 读到流末尾后退出客户端，不能继续循环读取 -1。
                        System.out.println("服务端已关闭连接");
                        return;
                    }
                    if (read>0){
                        buffer.flip();
                        System.out.println("服务端响应："+new String(buffer.array(),0,read,StandardCharsets.UTF_8));
                        break;
                    }

                    // 返回 0 时暂时没有响应，短暂等待以避免无 Selector 场景下的忙等。
                    Thread.sleep(10);
                }
            }
        }


    }
}
