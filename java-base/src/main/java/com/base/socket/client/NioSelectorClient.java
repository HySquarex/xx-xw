package com.base.socket.client;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Selector 客户端：连接后先发请求，每次读到响应数据后，再发送下一条请求。
 * 使用 UTF-8 编码，不处理拆包和粘包。
 * 连接本机 8000 端口。
 */
public class NioSelectorClient {
    static void main() throws IOException, InterruptedException {
        // 连接失败、读到流末尾或发生异常时，自动释放通道和 Selector。
        try (SocketChannel socket = SocketChannel.open();
             Selector selector = Selector.open()) {
            socket.configureBlocking(false);
            byte[] requestBytes = "你好服务端".getBytes(StandardCharsets.UTF_8);
            // 明确指定连接目标；只有连接尚未完成时，才需要等待 OP_CONNECT。
            boolean connect = socket.connect(new InetSocketAddress("127.0.0.1", 8000));
            if (!connect){
                // 提前保存首次请求，连接完成后由写事件使用这个缓冲区。
                socket.register(selector, SelectionKey.OP_CONNECT, ByteBuffer.wrap(requestBytes));
            }else{
                // connect() 返回 true 时连接已经完成，也必须注册后续事件，否则 select() 无事可处理。
                socket.register(selector, SelectionKey.OP_WRITE, ByteBuffer.wrap(requestBytes));
            }

            // 单个连接的读取由当前线程处理，可以复用缓冲区，减少每次读取时的分配。
            ByteBuffer readBuffer = ByteBuffer.allocate(1024);
            while (true) {
                selector.select();
                Set<SelectionKey> selectionKeys = selector.selectedKeys();
                Iterator<SelectionKey> iterator = selectionKeys.iterator();
                while (iterator.hasNext()) {
                    SelectionKey key = iterator.next();
                    // 只移出本轮待处理集合，不取消注册；下次就绪时仍会被选中。
                    iterator.remove();
                    if (!key.isValid()) {
                        continue;
                    }

                    // 连接就绪还需要 finishConnect() 确认结果；失败时会抛出异常。
                    if (key.isConnectable()) {
                        if (!socket.finishConnect()) {
                            // 连接仍未完成，保留 OP_CONNECT，不能提前进入读写阶段。
                            continue;
                        }
                        // interestOps 只改变后续关注的事件，不会立即改变本轮的就绪状态。
                        key.interestOps(SelectionKey.OP_WRITE);
                    }

                    // 可读时处理
                    if (key.isReadable()) {
                        // 恢复 position=0、limit=capacity，避免上次 flip() 限制本次可读入的长度。
                        readBuffer.clear();
                        int readLen = socket.read(readBuffer);
                        if (readLen == -1) {
                            // -1 表示读到对端发送方向的流末尾，本地通道仍需由 try 自动关闭。
                            System.out.println("服务端已关闭连接");
                            key.cancel();
                            return;
                        }
                        if (readLen == 0) {
                            // 暂时没有数据，继续等读事件，不能把空读取当成响应并发送下一条请求。
                            continue;
                        }
                        readBuffer.flip();
                        System.out.println("服务端响应：" + new String(readBuffer.array(), 0, readLen, StandardCharsets.UTF_8));
                        // 收到响应后才准备下一条请求，attachment 保存待发送缓冲区及其写入进度。
                        key.attach(ByteBuffer.wrap(requestBytes));
                        key.interestOps(SelectionKey.OP_WRITE);
                    }

                    if (key.isWritable()) {
                        // 必须继续写同一个缓冲区；重新创建会丢失进度，造成漏发或重复发送。
                        ByteBuffer buffer = (ByteBuffer) key.attachment();
                        socket.write(buffer);
                        // 非阻塞 write() 可能部分写入或返回 0；未写完时保留缓冲区及 OP_WRITE。
                        if (!buffer.hasRemaining()) {
                            key.attach(null);
                            // 写完后取消 OP_WRITE，避免持续可写导致空转，并等待服务端响应。
                            key.interestOps(SelectionKey.OP_READ);
                        }
                    }
                }
            }

        }


    }
}
