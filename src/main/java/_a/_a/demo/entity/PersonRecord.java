package _a._a.demo.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "person_records")
public class PersonRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;               // DB id

    @Column(name = "csv_id")
    private String csvId;          // id from CSV

    private String name;

    @Column(unique = true)
    private String email;

    private String phone;

    // constructors, getters, setters

    public PersonRecord() {}

    public PersonRecord(String csvId, String name, String email, String phone) {
        this.csvId = csvId;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    public Long getId() { return id; }
    public String getCsvId() { return csvId; }
    public void setCsvId(String csvId) { this.csvId = csvId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
