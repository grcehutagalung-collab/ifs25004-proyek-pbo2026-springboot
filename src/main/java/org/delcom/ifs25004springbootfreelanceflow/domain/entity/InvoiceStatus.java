package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

/** DRAFT, TERKIRIM, BATAL disimpan di DB; sisanya dihitung otomatis dari pembayaran dan jatuh tempo. */
public enum InvoiceStatus { DRAFT, TERKIRIM, DIBAYAR_SEBAGIAN, LUNAS, TELAT, BATAL }
