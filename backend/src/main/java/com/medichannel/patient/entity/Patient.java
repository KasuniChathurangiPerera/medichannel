
package com.medichannel.patient.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "patients")
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "full_name_ciphertext", nullable = false)
    private String fullNameCiphertext;

    @Column(name = "nic_ciphertext", nullable = false)
    private String nicCiphertext;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "nic_hmac", nullable = false, unique = true, length = 64)
    private String nicHmac;

    @Column(name = "date_of_birth_ciphertext", nullable = false)
    private String dateOfBirthCiphertext;

    @Column(name = "gender", nullable = false, length = 20)
    private String gender;

    @Column(name = "phone_ciphertext", nullable = false)
    private String phoneCiphertext;

    @Column(name = "address_ciphertext", nullable = false)
    private String addressCiphertext;

    public Patient() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getFullNameCiphertext() {
        return fullNameCiphertext;
    }

    public void setFullNameCiphertext(String fullNameCiphertext) {
        this.fullNameCiphertext = fullNameCiphertext;
    }

    public String getNicCiphertext() {
        return nicCiphertext;
    }

    public void setNicCiphertext(String nicCiphertext) {
        this.nicCiphertext = nicCiphertext;
    }

    public String getNicHmac() {
        return nicHmac;
    }

    public void setNicHmac(String nicHmac) {
        this.nicHmac = nicHmac;
    }

    public String getDateOfBirthCiphertext() {
        return dateOfBirthCiphertext;
    }

    public void setDateOfBirthCiphertext(String dateOfBirthCiphertext) {
        this.dateOfBirthCiphertext = dateOfBirthCiphertext;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getPhoneCiphertext() {
        return phoneCiphertext;
    }

    public void setPhoneCiphertext(String phoneCiphertext) {
        this.phoneCiphertext = phoneCiphertext;
    }

    public String getAddressCiphertext() {
        return addressCiphertext;
    }

    public void setAddressCiphertext(String addressCiphertext) {
        this.addressCiphertext = addressCiphertext;
    }
}
