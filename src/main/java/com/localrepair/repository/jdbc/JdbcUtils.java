package com.localrepair.repository.jdbc;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

// Utilidades reutilizables para lectura y escritura segura en JDBC (R1).
// Centraliza el tratamiento de nulos y conversiones de tipos fecha/hora y BigDecimal.
public final class JdbcUtils {

    private JdbcUtils() {
    }

    public static Integer getInteger(ResultSet rs, String columna) throws SQLException {
        int v = rs.getInt(columna);
        return rs.wasNull() ? null : v;
    }

    public static BigDecimal getBigDecimal(ResultSet rs, String columna) throws SQLException {
        return rs.getBigDecimal(columna);
    }

    public static LocalDateTime getLocalDateTime(ResultSet rs, String columna) throws SQLException {
        Timestamp ts = rs.getTimestamp(columna);
        return ts == null ? null : ts.toLocalDateTime();
    }

    public static LocalDate getLocalDate(ResultSet rs, String columna) throws SQLException {
        Date d = rs.getDate(columna);
        return d == null ? null : d.toLocalDate();
    }

    public static LocalTime getLocalTime(ResultSet rs, String columna) throws SQLException {
        Time t = rs.getTime(columna);
        return t == null ? null : t.toLocalTime();
    }

    public static void setNullableInt(PreparedStatement ps, int indice, Integer valor) throws SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.INTEGER);
        } else {
            ps.setInt(indice, valor);
        }
    }

    public static void setNullableBigDecimal(PreparedStatement ps, int indice, BigDecimal valor) throws SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.DECIMAL);
        } else {
            ps.setBigDecimal(indice, valor);
        }
    }

    public static void setNullableTimestamp(PreparedStatement ps, int indice, LocalDateTime valor) throws SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(indice, Timestamp.valueOf(valor));
        }
    }

    public static void setNullableDate(PreparedStatement ps, int indice, LocalDate valor) throws SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.DATE);
        } else {
            ps.setDate(indice, Date.valueOf(valor));
        }
    }

    public static void setNullableTime(PreparedStatement ps, int indice, LocalTime valor) throws SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.TIME);
        } else {
            ps.setTime(indice, Time.valueOf(valor));
        }
    }
}
