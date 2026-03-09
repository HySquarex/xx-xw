package com.study.puremybatis;

import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        try {
            // Initialize database
            initializeDatabase();

            // MyBatis setup
            String resource = "mybatis-config.xml";
            InputStream inputStream = Resources.getResourceAsStream(resource);
            SqlSessionFactory sqlSessionFactory = new SqlSessionFactoryBuilder().build(inputStream);

            try (SqlSession session = sqlSessionFactory.openSession()) {
                UserMapper mapper = session.getMapper(UserMapper.class);

                // Find all users
//                System.out.println("All users:");
//                List<User> users = mapper.findAll();
//                for (User user : users) {
//                    System.out.println(user);
//                }

                // Find user with id 1
                System.out.println("\nUser with id 1:");
                User user = mapper.findById(1L);
                System.out.println(user);

                // Insert a new user
                User newUser = new User();
                newUser.setName("Charlie");
                newUser.setEmail("charlie@example.com");
                mapper.insert(newUser);
                session.commit();

//                System.out.println("\nAfter inserting Charlie:");
//                users = mapper.findAll();
//                for (User u : users) {
//                    System.out.println(u);
//                }
            }

            // Shutdown the database
            shutdownDatabase();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void initializeDatabase() throws SQLException, IOException {
        System.out.println("Connecting to database...");
        Connection conn = DriverManager.getConnection("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1", "sa", "");
        System.out.println("Connected.");
        // Execute schema
        System.out.println("Reading schema.sql...");
        InputStream schemaStream = Resources.getResourceAsStream("db/schema.sql");
        String schemaSql = new String(schemaStream.readAllBytes());
        System.out.println("Schema SQL: " + schemaSql);
        String[] schemaStatements = schemaSql.split(";");
        for (String stmt : schemaStatements) {
            if (!stmt.trim().isEmpty()) {
                System.out.println("Executing: " + stmt.trim());
                conn.createStatement().execute(stmt.trim());
            }
        }
        System.out.println("Schema executed.");
        // Execute data
        System.out.println("Reading data.sql...");
        InputStream dataStream = Resources.getResourceAsStream("db/data.sql");
        String dataSql = new String(dataStream.readAllBytes());
        System.out.println("Data SQL: " + dataSql);
        String[] dataStatements = dataSql.split(";");
        for (String stmt : dataStatements) {
            if (!stmt.trim().isEmpty()) {
                System.out.println("Executing: " + stmt.trim());
                conn.createStatement().execute(stmt.trim());
            }
        }
        System.out.println("Data executed.");
        conn.close();
    }

    private static void shutdownDatabase() throws SQLException {
        Connection conn = DriverManager.getConnection("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1", "sa", "");
        conn.createStatement().execute("SHUTDOWN");
        conn.close();
    }
}
