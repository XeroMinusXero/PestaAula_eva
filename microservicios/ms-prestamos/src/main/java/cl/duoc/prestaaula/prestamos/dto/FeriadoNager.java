package cl.duoc.prestaaula.prestamos.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Un feriado de Nager.Date: {"date":"2026-12-25","localName":"Navidad","global":true}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FeriadoNager(String date, String localName, Boolean global) {}
