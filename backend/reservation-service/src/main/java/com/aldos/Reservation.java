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

    // Empty constructor for Jackson
    public Reservation() {
    }

    // Constructor for creating reservations
    public Reservation(String id, String customerName, String email,
                       String phone, int partySize, String date, String time) {

        this.id = id;
        this.customerName = customerName;
        this.email = email;
        this.phone = phone;
        this.partySize = partySize;
        this.date = date;
        this.time = time;
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public int getPartySize() {
        return partySize;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public int getTableNumber() {
        return tableNumber;
    }

    // Setters
    public void setId(String id) {
        this.id = id;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setPartySize(int partySize) {
        this.partySize = partySize;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public void setTime(String time) {
        this.time = time;
    }
    public void setTableNumber(int tableNumber) {
        this.tableNumber = tableNumber;
    }
}