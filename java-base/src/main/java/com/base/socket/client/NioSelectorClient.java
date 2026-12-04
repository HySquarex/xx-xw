package com.base.socket.client;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * NIO 客户端：连接后先发请求，每收到一条完整响应，再发送下一条请求。
 * 与服务端约定使用 UTF-8 编码，以换行符 \n 分隔消息。
 * 默认连接本机 7000 端口，也可通过第一个启动参数指定端口。
 */
public class NioSelectorClient {
    static void main() throws IOException, InterruptedException {
        SocketChannel socket = SocketChannel.open();
        socket.configureBlocking(false);
        //发起连接；非阻塞模式下可能立即返回 false，表示连接尚未完成
        socket.connect(new InetSocketAddress(8000));

        Selector selector = Selector.open();
        socket.register(selector, SelectionKey.OP_CONNECT);
        while (true) {
            selector.select();
            Set<SelectionKey> selectionKeys = selector.selectedKeys();
            Iterator<SelectionKey> iterator = selectionKeys.iterator();
            while (iterator.hasNext()) {
                SelectionKey key = iterator.next();
                if (key.isConnectable()) {
                    socket.finishConnect();
                    key.interestOps(SelectionKey.OP_WRITE);
                }

                if (key.isReadable()) {
                    ByteBuffer buffer = ByteBuffer.allocate(1024);
                    int readLen = socket.read(buffer);
                    buffer.flip();
                    System.out.println("服务端响应：" + new String(buffer.array(), 0, readLen, StandardCharsets.UTF_8));
                    key.interestOps(SelectionKey.OP_WRITE);
                    key.attach(ByteBuffer.wrap("这是服务端要回应的数据".getBytes(StandardCharsets.UTF_8)));
                }

                if (key.isWritable()) {
                    ByteBuffer buffer = ByteBuffer.wrap("你好服务端".getBytes(StandardCharsets.UTF_8));
                    socket.write(buffer);
                    key.interestOps(SelectionKey.OP_READ);
                }
            }
        }
    }
}
