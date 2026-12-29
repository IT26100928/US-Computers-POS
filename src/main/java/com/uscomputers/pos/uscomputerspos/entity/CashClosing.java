
package com.uscomputers.pos.uscomputerspos.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "cash_closings")
public class CashClosing {

    // Primary key
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Unique daily identifier for the shared cash drawer
    @Column(name = "closing_day")
    private LocalDate closingDay;

    private double expectedCash;

    private double actualCash;

    private double difference;

    private String username;

    private LocalDateTime closingDate;

    public CashClosing() {
    }

    // Automatically assign dates before inserting
    @PrePersist
    public void onCreate() {

        if (closingDate == null) {
            closingDate = LocalDateTime.now();
        }

        if (closingDay == null) {
            closingDay = closingDate.toLocalDate();
        }
    }

    public Long getId() {
        return id;
    }

    public LocalDate getClosingDay() {
        return closingDay;
    }

    public void setClosingDay(LocalDate closingDay) {
        this.closingDay = closingDay;
    }

    public double getExpectedCash() {
        return expectedCash;
    }

    public void setExpectedCash(double expectedCash) {
        this.expectedCash = expectedCash;
    }

    public double getActualCash() {
        return actualCash;
    }

    public void setActualCash(double actualCash) {
        this.actualCash = actualCash;
    }

    public double getDifference() {
        return difference;
    }

    public void setDifference(double difference) {
        this.difference = difference;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public LocalDateTime getClosingDate() {
        return closingDate;
    }
}
