package com.base.socket.server;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class BioMultiSocketServer {
    static void main() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket()) {
            serverSocket.bind(new InetSocketAddress(6000));
            System.out.println("服务端启动，等待连接。。。。");
            while (true) {
                // 循环接受连接
                Socket accept = serverSocket.accept();
                // 接受到一个连接就创建一个现场来处理这个连接发送的数据
                new Thread(() -> {
                    try {
                        InputStream inputStream = accept.getInputStream();
                        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                        OutputStream outputStream = accept.getOutputStream();
                        // 能读到消息就说明连接还在
                        String s;
                        // 客户端没有断开的并且没有发送消息的时候readline会阻塞在这里
                        while ((s = reader.readLine()) != null) {
                            if (s != null && !s.isEmpty()) {
                                System.out.println("客户端发送数据：" + s);
                                outputStream.write("服务端已经收到数据了\n".getBytes(StandardCharsets.UTF_8));
                                outputStream.flush();
                            }

                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    } finally {
                        try {
                            accept.close();
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    }

                }).start();


            }

        }

    }
}
