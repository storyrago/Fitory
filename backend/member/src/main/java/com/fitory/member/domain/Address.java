package com.fitory.member.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "addresses")
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 회원은 번호로만 가리킨다. 배송지를 다룰 때 회원 엔티티를 함께 읽을 일이 없다. */
    private Long memberId;

    private String label;
    private String recipient;
    private String phone;
    private String zipcode;
    private String address1;
    private String address2;

    @Column(name = "is_default")
    private boolean defaultAddress;

    private Instant createdAt;

    protected Address() {}

    public Address(Long memberId, String label, String recipient, String phone, String zipcode,
                   String address1, String address2, boolean defaultAddress, Instant createdAt) {
        this.memberId = memberId;
        this.label = label;
        this.recipient = recipient;
        this.phone = phone;
        this.zipcode = zipcode;
        this.address1 = address1;
        this.address2 = address2;
        this.defaultAddress = defaultAddress;
        this.createdAt = createdAt;
    }

    /** 기본 지정 여부는 바꾸지 않는다. */
    public void change(String label, String recipient, String phone, String zipcode, String address1, String address2) {
        this.label = label;
        this.recipient = recipient;
        this.phone = phone;
        this.zipcode = zipcode;
        this.address1 = address1;
        this.address2 = address2;
    }

    public Long getId() { return id; }
    public Long getMemberId() { return memberId; }
    public String getLabel() { return label; }
    public String getRecipient() { return recipient; }
    public String getPhone() { return phone; }
    public String getZipcode() { return zipcode; }
    public String getAddress1() { return address1; }
    public String getAddress2() { return address2; }
    public boolean isDefaultAddress() { return defaultAddress; }
    public Instant getCreatedAt() { return createdAt; }
}
