package com.xx.pojo;

import lombok.Data;

import java.util.List;

@Data
public class BigObject {
    private String name;
    private String desc;
    private Long id;
    private int age;
    private List<String> list;
    private BigObject() {
        name = generateRandomString(1000);
        desc = generateRandomString(5000);
        id = System.currentTimeMillis();
        age = (int) (Math.random() * 100);
        list = java.util.Collections.nCopies(1000, generateRandomString(100));
    }

    public static BigObject getInstance() {
        return new BigObject();
    }
    public static String generateRandomString(int length) {
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder randomString = new StringBuilder(length);
        java.util.Random random = new java.util.Random();

        for (int i = 0; i < length; i++) {
            int randomIndex = random.nextInt(characters.length());
            randomString.append(characters.charAt(randomIndex));
        }

        return randomString.toString();
    }
    
}
