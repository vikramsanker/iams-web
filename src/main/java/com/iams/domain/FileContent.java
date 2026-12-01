package com.iams.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "file_content")
public class FileContent extends BaseEntity {

    // Plain binary rather than @Lob, so it maps to varbinary(max) on SQL Server, bytea on
    // PostgreSQL, longblob on MySQL and BLOB on H2 alike.
    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false)
    private byte[] data;

    public byte[] getData() { return data; }
    public void setData(byte[] data) { this.data = data; }
}
