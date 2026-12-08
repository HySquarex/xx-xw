package com.base.socket.server;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * 演示 Redis 6 之前的核心请求路径：主线程接收连接、读取、解析、执行命令并写回响应。
 * <p>
 * 监听 8001 端口，支持 PING、SET key value、GET key，每条命令以换行结束。
 * 这里的单线程仅指网络和命令处理路径，Redis 的持久化等后台工作不在演示范围内。
 */
public class RedisBefore6SocketServer {
    /**
     * 启动单线程事件循环。
     *
     * @param args 未使用的启动参数
     * @throws IOException 创建监听资源或监听事件失败时抛出
     */
    public static void main(String[] args) throws IOException {
        Map<String, String> database = new HashMap<>();
        try (ServerSocketChannel server = ServerSocketChannel.open();
             Selector selector = Selector.open()) {
            server.bind(new InetSocketAddress(8001));
            server.configureBlocking(false);
            server.register(selector, SelectionKey.OP_ACCEPT);
            System.out.println("Redis 6 之前的单线程 demo 已启动，端口：8001");
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    selector.select();
                    Iterator<SelectionKey> iterator = selector.selectedKeys().iterator();
                    while (iterator.hasNext()) {
                        SelectionKey key = iterator.next();
                        iterator.remove();
                        if (!key.isValid()) {
                            continue;
                        }
                        if (key.isAcceptable()) {
                            acceptClient(server, selector);
                            continue;
                        }

                        Client client = (Client) key.attachment();
                        if (key.isReadable()) {
                            client.readRequest();
                            client.executeCommands(database);
                        }
                        // 新响应先直接尝试写出；写不完才关注 OP_WRITE，避免一直监听可写导致空转。
                        if (key.isWritable() || client.hasReplies()) {
                            client.writeReplies();
                        }
                        client.updateInterestOps();
                    }
                }
            } finally {
                closeClients(selector);
            }
        }
    }

    /**
     * 接收一个客户端，并为它保存独立的请求和响应缓冲区。
     *
     * @param server 接收连接的服务端通道
     * @param selector 主线程使用的事件选择器
     * @throws IOException 接收连接失败时抛出
     */
    static void acceptClient(ServerSocketChannel server, Selector selector) throws IOException {
        SocketChannel channel = server.accept();
        if (channel == null) {
            return;
        }
        try {
            channel.configureBlocking(false);
            SelectionKey key = channel.register(selector, SelectionKey.OP_READ);
            key.attach(new Client(channel, key));
            System.out.printf("[%s] 接收连接：%s%n", Thread.currentThread().getName(), channel);
        } catch (IOException e) {
            // 新连接初始化失败只清理这个连接，不影响已经接入的客户端。
            channel.close();
            System.err.println("初始化客户端连接失败：" + e.getMessage());
        }
    }

    /**
     * 关闭所有客户端；关闭 Selector 本身不会关闭它注册的通道。
     *
     * @param selector 保存客户端注册信息的选择器
     */
    static void closeClients(Selector selector) {
        for (SelectionKey key : selector.keys()) {
            if (key.attachment() instanceof Client client) {
                client.close();
            }
        }
    }

    /**
     * 两个示例共用的连接状态；Redis 6 示例只改变调度方式，不改变命令行为。
     * <p>
     * 同一个连接的读、执行和写阶段不能重叠，Redis 6 示例通过等待整批任务完成保证这一点。
     */
    static final class Client {
        private final SocketChannel channel;
        private final SelectionKey key;
        private final ByteBuffer readBuffer = ByteBuffer.allocate(4096);
        private final ByteArrayOutputStream queryBuffer = new ByteArrayOutputStream();
        private final Deque<ByteBuffer> replies = new ArrayDeque<>();
        private String[] pendingCommand;
        private boolean inputClosed;
        private IOException failure;

        /**
         * 初始化一个客户端的独立状态。
         *
         * @param channel 客户端通道
         * @param key 客户端在主线程 Selector 中的注册信息
         */
        Client(SocketChannel channel, SelectionKey key) {
            this.channel = channel;
            this.key = key;
        }

        /**
         * 尝试读取数据，并解析第一条完整命令，尚未完整的字节保留到下一次读取。
         */
        void readRequest() {
            try {
                readBuffer.clear();
                int length = channel.read(readBuffer);
                if (length == -1) {
                    // 对端半关闭后仍可以接收响应，等已有响应全部发送再关闭连接。
                    inputClosed = true;
                    return;
                }
                if (length == 0) {
                    return;
                }
                queryBuffer.write(readBuffer.array(), 0, length);
                System.out.printf("[%s] 读取 %d 字节：%s%n", Thread.currentThread().getName(), length, channel);
                // Redis 6 的多线程读也可解析首条命令，但执行必须留给主线程。
                pendingCommand = parseCommand();
            } catch (IOException e) {
                failure = e;
            }
        }

        /**
         * 执行首条待处理命令，再解析并执行缓冲区内剩余的完整命令。
         *
         * @param database 只由主线程访问的演示键值库
         */
        void executeCommands(Map<String, String> database) {
            if (failure != null) {
                return;
            }
            while (pendingCommand != null) {
                String[] command = pendingCommand;
                String response;
                String name = command[0].toUpperCase(Locale.ROOT);
                if (name.equals("PING") && command.length == 1) {
                    response = "PONG";
                } else if (name.equals("SET") && command.length == 3) {
                    database.put(command[1], command[2]);
                    response = "OK";
                } else if (name.equals("GET") && command.length == 2) {
                    response = database.getOrDefault(command[1], "(nil)");
                } else {
                    response = "ERR 支持 PING、SET key value、GET key";
                }
                System.out.printf("[%s] 执行命令：%s，响应：%s%n", Thread.currentThread().getName(),
                        String.join(" ", command), response);
                replies.add(ByteBuffer.wrap((response + "\r\n").getBytes(StandardCharsets.UTF_8)));
                pendingCommand = parseCommand();
            }
        }

        /**
         * 顺序发送已准备的响应；遇到部分写或暂时不可写时保留缓冲区进度。
         */
        void writeReplies() {
            if (failure != null) {
                return;
            }
            try {
                while (!replies.isEmpty()) {
                    ByteBuffer reply = replies.peek();
                    int length = channel.write(reply);
                    System.out.printf("[%s] 写出 %d 字节：%s%n", Thread.currentThread().getName(), length, channel);
                    if (reply.hasRemaining()) {
                        return;
                    }
                    replies.remove();
                }
            } catch (IOException e) {
                failure = e;
            }
        }

        /**
         * 在主线程中更新关注事件，或清理读取结束及发生 I/O 错误的连接。
         */
        void updateInterestOps() {
            if (failure != null) {
                System.err.println("客户端 I/O 失败：" + failure.getMessage());
                close();
                return;
            }
            if (inputClosed && !hasReplies()) {
                close();
                return;
            }
            int interestOps = 0;
            if (!inputClosed) {
                interestOps |= SelectionKey.OP_READ;
            }
            if (hasReplies()) {
                interestOps |= SelectionKey.OP_WRITE;
            }
            // 允许同时关注读写：等待旧响应写出时，也可以读取并按序处理后续请求。
            key.interestOps(interestOps);
        }

        /**
         * 判断当前连接是否仍有响应需要发送。
         *
         * @return 有尚未发送完成的响应时返回 true
         */
        boolean hasReplies() {
            return !replies.isEmpty();
        }

        /**
         * 从字节缓冲区取出一条以换行结束的命令。
         *
         * @return 命令及参数；尚无完整命令时返回 null
         */
        private String[] parseCommand() {
            byte[] bytes = queryBuffer.toByteArray();
            for (int index = 0; index < bytes.length; index++) {
                if (bytes[index] == '\n') {
                    // 保留完整字节再解码，UTF-8 字符跨两次 read 时不会被提前截断。
                    String line = new String(bytes, 0, index, StandardCharsets.UTF_8).trim();
                    queryBuffer.reset();
                    queryBuffer.write(bytes, index + 1, bytes.length - index - 1);
                    // shortcut: 使用换行和空格划分的文本协议；学习真实客户端协议时再实现 RESP 与引号转义。
                    return line.split("\\s+", 3);
                }
            }
            return null;
        }

        /**
         * 取消事件注册并关闭当前连接。
         */
        private void close() {
            key.cancel();
            try {
                channel.close();
                System.out.printf("[%s] 关闭连接：%s%n", Thread.currentThread().getName(), channel);
            } catch (IOException e) {
                System.err.println("关闭客户端连接失败：" + e.getMessage());
            }
        }
    }
}
