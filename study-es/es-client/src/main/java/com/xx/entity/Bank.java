package com.xx.entity;

import lombok.Data;

/**
 * {
 * "account_number": 1,
 * "balance": 39225,
 * "firstname": "Amber",
 * "lastname": "Duke",
 * "age": 32,
 * "gender": "M",
 * "address": "880 Holmes Lane",
 * "employer": "Pyrami",
 * "email": "amberduke@pyrami.com",
 * "city": "Brogan",
 * "state": "IL"
 * }
 * 银行信息账号信息类
 */
@Data
public class Bank {
    private int accountNumber;
    private String firstname;
    private String address;
    private int balance;
    private String gender;
    private String city;
    private String employer;
    private String state;
    private int age;
    private String email;
    private String lastname;
}
