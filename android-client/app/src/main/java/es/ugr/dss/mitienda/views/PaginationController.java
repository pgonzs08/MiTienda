package es.ugr.dss.mitienda.views;

import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import es.ugr.dss.mitienda.R;
import es.ugr.dss.mitienda.model.PageInfo;

/**
 * Botones «Anterior» y «Siguiente» y el texto «Página X de Y» de una lista paginada.
 *
 * Lo usan el catálogo y la gestión de productos. La actividad pide las páginas al
 * servidor y avisa al controlador de cada paso:
 * <ol>
 *   <li>{@link #onLoadStarted(int)} antes de pedir una página (bloquea los botones);</li>
 *   <li>{@link #onPageLoaded(PageInfo)} cuando llega bien;</li>
 *   <li>{@link #onLoadFailed()} si falla.</li>
 * </ol>
 * En la primera página «Anterior» está deshabilitado y en la última lo está «Siguiente».
 */
public class PaginationController {

    /** Carga la página indicada (empezando en 0). */
    public interface PageLoader {
        void loadPage(int page);
    }

    /** Valor de {@link #onPageLoaded(PageInfo)} cuando la página se puede mostrar. */
    public static final int NO_REDIRECT = -1;

    private final Button btnPrev;
    private final Button btnNext;
    private final TextView txtIndicator;

    /** Página que se muestra (o se está cargando), empezando en 0. */
    private int currentPage = 0;
    /** Página que se mostraba antes de la carga en curso. */
    private int previousPage = 0;
    /** Última página cargada correctamente; null hasta la primera carga. */
    private PageInfo lastPageInfo;

    public PaginationController(@NonNull Button btnPrev,
                                @NonNull Button btnNext,
                                @NonNull TextView txtIndicator,
                                @NonNull PageLoader loader) {
        this.btnPrev = btnPrev;
        this.btnNext = btnNext;
        this.txtIndicator = txtIndicator;

        btnPrev.setOnClickListener(v -> {
            if (currentPage > 0) {
                loader.loadPage(currentPage - 1);
            }
        });
        btnNext.setOnClickListener(v -> loader.loadPage(currentPage + 1));
        setButtonsEnabled(false, false);
    }

    public int getCurrentPage() {
        return currentPage;
    }

    /** Para restaurar la página tras recrear la actividad. */
    public void setCurrentPage(int page) {
        currentPage = Math.max(0, page);
    }

    @Nullable
    public PageInfo getLastPageInfo() {
        return lastPageInfo;
    }

    /** Se va a pedir {@code page}: mientras llega, los botones se bloquean. */
    public void onLoadStarted(int page) {
        previousPage = currentPage;
        currentPage = Math.max(0, page);
        setButtonsEnabled(false, false);
    }

    /**
     * Ha llegado una página.
     *
     * @return {@link #NO_REDIRECT} si se puede mostrar, o la página que hay que cargar en su
     * lugar si la pedida ya no existe (p. ej. se borraron productos mientras tanto)
     */
    public int onPageLoaded(@NonNull PageInfo pageInfo) {
        if (pageInfo.isBeyondLastPage()) {
            return pageInfo.lastPageIndex();
        }
        currentPage = pageInfo.getNumber();
        lastPageInfo = pageInfo;
        render(pageInfo);
        return NO_REDIRECT;
    }

    /** Ha fallado la carga: se sigue en la página anterior, con los botones como estaban. */
    public void onLoadFailed() {
        if (lastPageInfo != null) {
            currentPage = previousPage;
            render(lastPageInfo);
        }
    }

    /**
     * Página en la que quedará un producto recién añadido, que va al final del catálogo
     * (ordenado por id). Si no se conoce el total, la página actual.
     */
    public int pageForNewItem() {
        if (lastPageInfo == null || lastPageInfo.getSize() <= 0) {
            return currentPage;
        }
        return (int) (lastPageInfo.getTotalElements() / lastPageInfo.getSize());
    }

    private void render(@NonNull PageInfo pageInfo) {
        setButtonsEnabled(pageInfo.hasPrevious(), pageInfo.hasNext());
        int totalPages = Math.max(1, pageInfo.getTotalPages());
        txtIndicator.setText(txtIndicator.getContext().getString(R.string.catalog_page_format,
                Math.min(pageInfo.getNumber() + 1, totalPages), totalPages));
    }

    private void setButtonsEnabled(boolean prev, boolean next) {
        btnPrev.setEnabled(prev);
        btnNext.setEnabled(next);
    }
}
