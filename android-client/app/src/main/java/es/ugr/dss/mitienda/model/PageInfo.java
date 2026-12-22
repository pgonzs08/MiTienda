package es.ugr.dss.mitienda.model;

import com.google.gson.annotations.SerializedName;

/**
 * Bloque {@code "page"} de las respuestas paginadas de Spring Data REST:
 * <pre>
 * "page": { "size": 10, "totalElements": 23, "totalPages": 3, "number": 0 }
 * </pre>
 * {@code number} empieza en 0.
 */
public class PageInfo {

    @SerializedName("size")
    private int size;

    @SerializedName("totalElements")
    private long totalElements;

    @SerializedName("totalPages")
    private int totalPages;

    @SerializedName("number")
    private int number;

    public PageInfo() {
    }

    public PageInfo(int number, int size, long totalElements, int totalPages) {
        this.number = number;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
    }

    /** Página de un único bloque, para respuestas sin información de paginación. */
    public static PageInfo single(int itemCount) {
        return new PageInfo(0, itemCount, itemCount, itemCount > 0 ? 1 : 0);
    }

    public int getSize() {
        return size;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public int getTotalPages() {
        return totalPages;
    }

    /** Número de página, empezando en 0. */
    public int getNumber() {
        return number;
    }

    /** ¿Es la primera página? */
    public boolean isFirst() {
        return number <= 0;
    }

    /** ¿Es la última página? Un catálogo vacío tiene una sola página, que es primera y última. */
    public boolean isLast() {
        return totalPages <= 0 || number >= totalPages - 1;
    }

    public boolean hasPrevious() {
        return !isFirst();
    }

    public boolean hasNext() {
        return !isLast();
    }

    /**
     * La página pedida ya no existe (p. ej. se borraron productos mientras se navegaba):
     * el servidor responde con una lista vacía y un número mayor que el de la última página.
     */
    public boolean isBeyondLastPage() {
        return totalPages > 0 && number >= totalPages;
    }

    /** Índice de la última página que existe (0 si no hay productos). */
    public int lastPageIndex() {
        return Math.max(0, totalPages - 1);
    }
}
