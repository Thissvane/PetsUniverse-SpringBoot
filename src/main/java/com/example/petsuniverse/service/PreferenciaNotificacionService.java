package com.example.petsuniverse.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.stereotype.Service;

@Service
public class PreferenciaNotificacionService {
    private final JdbcTemplate jdbc;

    public PreferenciaNotificacionService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Preferencias consultar(Integer usuarioId) {
        try {
            return jdbc.query("select recibe_correo, recibe_whatsapp from usuario_preferencia_notificacion where usuario_id_usuario = ?",
                    (ResultSetExtractor<Preferencias>) rs -> rs.next()
                            ? new Preferencias(rs.getBoolean("recibe_correo"), rs.getBoolean("recibe_whatsapp"), true)
                            : new Preferencias(true, true, true), usuarioId);
        } catch (org.springframework.dao.DataAccessException ex) {
            return new Preferencias(true, true, false);
        }
    }

    public boolean guardar(Integer usuarioId, boolean correo, boolean whatsapp) {
        try {
            jdbc.update("insert into usuario_preferencia_notificacion "
                            + "(usuario_id_usuario, recibe_correo, recibe_whatsapp) values (?, ?, ?) "
                            + "on duplicate key update recibe_correo = values(recibe_correo), "
                            + "recibe_whatsapp = values(recibe_whatsapp)",
                    usuarioId, correo, whatsapp);
            return true;
        } catch (org.springframework.dao.DataAccessException ex) {
            return false;
        }
    }

    public record Preferencias(boolean recibeCorreo, boolean recibeWhatsapp, boolean tablaDisponible) { }
}
