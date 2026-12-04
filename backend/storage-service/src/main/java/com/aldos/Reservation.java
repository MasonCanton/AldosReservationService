package com.aldos;

public class Reservation {
    private String id;
    private String customerName;
    private String email;
    private String phone;
    private int partySize;
    private String date;
    private String time;
    private int tableNumber;

    public Reservation() {
    }

    public Reservation(String id, String customerName, String email,
                       String phone, int partySize, String date,
                       String time, int tableNumber) {
        this.id = id;
        this.customerName = customerName;
        this.email = email;
        this.phone = phone;
        this.partySize = partySize;
        this.date = date;
        this.time = time;
        this.tableNumber = tableNumber;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public int getPartySize() {
        return partySize;
    }

    public void setPartySize(int partySize) {
        this.partySize = partySize;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public int getTableNumber() {
        return tableNumber;
    }

    public void setTableNumber(int tableNumber) {
        this.tableNumber = tableNumber;
    }
}