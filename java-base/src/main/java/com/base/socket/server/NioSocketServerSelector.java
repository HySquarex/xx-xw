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
 * 基于 Selector 的 NIO 服务端：使用 UTF-8 编码，不处理拆包和粘包。
 * 监听 8000 端口。
 */
public class NioSocketServerSelector {
    public static void main(String[] args) throws IOException {
        // 服务端退出或初始化失败时，自动关闭监听通道和 Selector。
        try (ServerSocketChannel server = ServerSocketChannel.open();
             Selector selector = Selector.open()) {
            server.bind(new InetSocketAddress(8000));
            server.configureBlocking(false);
            server.register(selector,SelectionKey.OP_ACCEPT);

            ByteBuffer buffer = ByteBuffer.allocate(1024);
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    selector.select();
                    Set<SelectionKey> selectionKeys = selector.selectedKeys();
                    Iterator<SelectionKey> iterator = selectionKeys.iterator();
                    while (iterator.hasNext()){
                        SelectionKey key = iterator.next();
                        iterator.remove();
                        if (!key.isValid()) {
                            continue;
                        }

                        SocketChannel clientClient = null;
                        try {
                            if (key.isAcceptable()){
                                ServerSocketChannel serverSocketChannel = (ServerSocketChannel) key.channel();
                                clientClient = serverSocketChannel.accept();
                                // 非阻塞 accept() 可能没有取得连接，不能直接使用返回值。
                                if (clientClient == null) {
                                    continue;
                                }
                                clientClient.configureBlocking(false);
                                clientClient.register(selector,SelectionKey.OP_READ);
                                continue;
                            }
                            clientClient = (SocketChannel) key.channel();

                            if (key.isReadable()){
                                buffer.clear();
                                int readLen = clientClient.read(buffer);
                                // -1 表示对端发送方向已结束，本地通道仍需主动关闭，避免反复收到读事件。
                                if (readLen == -1) {
                                    key.cancel();
                                    clientClient.close();
                                    continue;
                                }
                                // 0 表示暂时没有读到数据，本次不能按请求处理。
                                if (readLen == 0) {
                                    continue;
                                }
                                buffer.flip();
                                System.out.println("收到客户端请求："+new String(buffer.array(),0,readLen,StandardCharsets.UTF_8));
                                key.interestOps(SelectionKey.OP_WRITE);
                                key.attach(ByteBuffer.wrap("这是服务端要回应的数据".getBytes(StandardCharsets.UTF_8)));
                            }

                            if (key.isWritable()){
                                ByteBuffer burrer = (ByteBuffer) key.attachment();
                                clientClient.write(burrer);
                                // 未写完时保留缓冲区和写事件，下次从当前 position 继续写。
                                // 全部写完后切回读事件，避免持续可写导致空转，并接收下一次请求。
                                if (!burrer.hasRemaining()) {
                                    key.attach(null);
                                    key.interestOps(SelectionKey.OP_READ);
                                }
                            }
                        } catch (IOException e) {
                            // accept() 本身失败属于监听通道异常，交给外层释放服务端资源。
                            if (clientClient == null) {
                                throw e;
                            }
                            // 单个客户端的异常只关闭该连接；新连接注册失败时不能取消监听 key。
                            if (key.channel() == clientClient) {
                                key.cancel();
                            }
                            try {
                                clientClient.close();
                            } catch (IOException closeException) {
                                e.addSuppressed(closeException);
                            }
                            e.printStackTrace();
                        }
                    }
                }
            } finally {
                // Selector.close() 不会关闭已注册的客户端通道，需要分别释放。
                for (SelectionKey key : selector.keys()) {
                    if (key.channel() instanceof SocketChannel) {
                        try {
                            key.channel().close();
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
        }
    }


}
