package com.base.socket.client;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * bio 模式的客户端，主要逻辑就是完成一次发送消息，然后读取服务端响应内容
 */
public class SocketClient {
    static void main() throws IOException {
        try(Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(6000));
            OutputStream os = socket.getOutputStream();
            InputStream is = socket.getInputStream();

            BufferedReader reader = new BufferedReader(new InputStreamReader(is));
            os.write("hello o am client\n".getBytes(StandardCharsets.UTF_8));
            os.flush();

            String s = reader.readLine();
            System.out.println("服务端响应："+s);


            os.write("hello o am client1\n".getBytes(StandardCharsets.UTF_8));
            os.flush();

            // 阻止关闭socket
            System.in.read();
        }
    }
}
