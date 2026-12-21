let lastAddedProductId = null;
let toastTimeout = null;
const TOAST_DURATION = 3000; // Duración de 3 segundos

function getCsrfData() {
    const csrfInput = document.querySelector('input[name="_csrf"]');
    const csrfMetaHeader = document.querySelector('meta[name="_csrf_header"]');
    const csrfMetaToken = document.querySelector('meta[name="_csrf"]');

    return {
        param: csrfInput ? csrfInput.name : '_csrf',
        headerName: csrfMetaHeader ? csrfMetaHeader.getAttribute('content') : 'X-CSRF-TOKEN',
        token: csrfInput ? csrfInput.value : (csrfMetaToken ? csrfMetaToken.getAttribute('content') : '')
    };
}

// Función para iniciar o reiniciar la cuenta atrás de ocultado
function startToastTimer() {
    clearTimeout(toastTimeout);
    toastTimeout = setTimeout(() => {
        const toastEl = document.getElementById('cartSnackbar');
        if (!toastEl) return;
        const toast = bootstrap.Toast.getInstance(toastEl);
        if (toast) {
            toast.hide();
        }
    }, TOAST_DURATION);
}

// Función para pausar el temporizador
function stopToastTimer() {
    clearTimeout(toastTimeout);
}

// Configurar los detectores de eventos al cargar la página
document.addEventListener('DOMContentLoaded', () => {
    const toastEl = document.getElementById('cartSnackbar');
    if (toastEl) {
        // Pausar el cierre automático al pasar el ratón por encima
        toastEl.addEventListener('mouseenter', () => {
            stopToastTimer();
        });

        // Reanudar el temporizador de 3 segundos al quitar el ratón
        toastEl.addEventListener('mouseleave', () => {
            startToastTimer();
        });
    }

    // Configurar acción del botón "Deshacer" -> POST /api/cart/undo/{id}
    const undoBtn = document.getElementById('undoCartBtn');
    if (undoBtn) {
        undoBtn.addEventListener('click', function () {
            if (!lastAddedProductId) return;

            stopToastTimer();

            const csrf = getCsrfData();
            const headers = {};
            if (csrf.token) {
                headers[csrf.headerName] = csrf.token;
            }

            fetch(`/api/cart/undo/${lastAddedProductId}`, {
                method: 'POST',
                headers: headers
            })
            .then(response => {
                if (response.ok) {
                    lastAddedProductId = null;
                    const snackbarEl = document.getElementById('cartSnackbar');
                    const toast = snackbarEl ? bootstrap.Toast.getInstance(snackbarEl) : null;
                    if (toast) toast.hide();
                } else {
                    console.error('Error al deshacer añadido. Estado HTTP:', response.status);
                }
            })
            .catch(error => console.error('Error al deshacer:', error));
        });
    }
});

// Añadir producto -> POST /api/cart/add/{id}
function addToCartAjax(event, formElement) {
    event.preventDefault();

    const productId = formElement.getAttribute('data-product-id');
    const url = productId ? `/api/cart/add/${productId}` : formElement.action;
    const productName = formElement.getAttribute('data-product-name') || 'Producto';

    const csrf = getCsrfData();
    const headers = {};
    if (csrf.token) {
        headers[csrf.headerName] = csrf.token;
    }

    fetch(url, {
        method: 'POST',
        headers: headers
    })
    .then(response => {
        if (response.ok) {
            lastAddedProductId = productId;

            const snackbarMsg = document.querySelector('#cartSnackbar .toast-body span');
            if (snackbarMsg) {
                snackbarMsg.textContent = `"${productName}" añadido al carrito`;
            }

            const toastEl = document.getElementById('cartSnackbar');
            if (toastEl) {
                const toast = bootstrap.Toast.getOrCreateInstance(toastEl, { autohide: false });
                toast.show();
                startToastTimer();
            }
        } else {
            alert('No se pudo añadir el producto al carrito.');
        }
    })
    .catch(error => console.error('Error al añadir al carrito:', error));
}

// Helper opcional si necesitas eliminar directamente un producto -> DELETE /api/cart/delete/{id}
function deleteProductFromCart(productId) {
    if (!productId) return Promise.reject(new Error('ID de producto no válido'));

    const csrf = getCsrfData();
    const headers = {};
    if (csrf.token) {
        headers[csrf.headerName] = csrf.token;
    }

    return fetch(`/api/cart/delete/${productId}`, {
        method: 'DELETE',
        headers: headers
    });
}