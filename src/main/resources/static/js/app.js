(function () {
    // Bootstrap 5 ya no expone los modales como plugins de jQuery.
    // getOrCreateInstance no existe en Bootstrap 5.0, así que creamos el
    // modal manualmente si todavía no hay una instancia.
    function getModal(element) {
        return bootstrap.Modal.getInstance(element) || new bootstrap.Modal(element);
    }

    function showModal($element) {
        const element = $element.get(0);
        if (element && window.bootstrap) {
            getModal(element).show();
        }
    }

    function hideModal($element) {
        const element = $element.get(0);
        if (element && window.bootstrap) {
            getModal(element).hide();
        }
    }

    const infoProduct = $("#infoProduct");

    $("a.open-info-product").click(function (event) {
        event.preventDefault();
        const id = $(this).attr('data-id');
        const href = `/api/productos/${id}`;

        fetch(href)
            .then(response => {
                if (!response.ok) throw new Error(`Error HTTP: ${response.status}`);
                return response.json();
            })
            .then(data => {
                $(infoProduct).find("#productName").text(data.name);
                $(infoProduct).find("#productPrice").text(data.price);
                $(infoProduct).find("#productImage").attr("src", "/img/" + data.photo);
                showModal(infoProduct);
            })
            .catch(error => console.error('Error al cargar el producto:', error));
    });

    $(".closeInfoProduct").click(function () {
        hideModal(infoProduct);
    });

    const cartModal = $("#cart-modal");
    let currentCartProductId = null;

    $("a.add-to-cart").click(function (event) {
        event.preventDefault();
        const id = $(this).attr('data-id');
        currentCartProductId = id;

        const formData = new FormData();
        formData.append('id', id);
        formData.append('quantity', 1);

        fetch('/cart/add', {
            method: 'POST',
            body: formData
        })
        .then(response => {
            if (!response.ok) throw new Error(`Error HTTP: ${response.status}`);
            return response.json();
        })
        .then(data => {
            $(cartModal).find("#cartModalName").text(data.name);
            $(cartModal).find("#cartModalImage").attr("src", "/img/" + data.photo);
            $(cartModal).find("#cartModalQuantity").val(data.quantity);

            $("#cart-total-badge").text(data.totalItems);

            showModal(cartModal);
        })
        .catch(error => console.error('Error al añadir al carrito:', error));
    });
     
    $(".closeCart").click(function () {
        hideModal(cartModal);
    });

    $("#cartModalUpdate").click(function () {
        const qty = $("#cartModalQuantity").val();
        if (!currentCartProductId) return;

        const formData = new URLSearchParams();
        formData.append('id', currentCartProductId);
        formData.append('quantity', qty);

        fetch('/cart/update', {
            method: 'PATCH',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: formData.toString()
        })
        .then(response => response.json())
        .then(data => {
            $("#cart-total-badge").text(data.totalItems);
            hideModal(cartModal);
        })
        .catch(error => console.error('Error al actualizar:', error));
    });

    function formatEuro(value) {
        return Number(value || 0).toFixed(2).replace('.', ',') + ' \u20AC';
    }

    $(".cart-item-qty").on('change', function () {
        const $input = $(this);
        const id = $input.data('id');
        let quantity = parseInt($input.val(), 10);
        if (isNaN(quantity) || quantity < 1) {
            quantity = 1;
            $input.val(1);
        }

        const params = new URLSearchParams();
        params.append('id', id);
        params.append('quantity', quantity);

        fetch('/cart/update', {
            method: 'PATCH',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: params.toString()
        })
        .then(response => {
            if (!response.ok) throw new Error(`Error HTTP: ${response.status}`);
            return response.json();
        })
        .then(data => {
            $("#cart-total-badge").text(data.totalItems);
            $("#cart-total-price").text(formatEuro(data.totalCart));
        })
        .catch(error => console.error('Error:', error));
    });

    $(".remove-from-cart").click(function () {
        const id = $(this).data('id');

        const params = new URLSearchParams();
        params.append('id', id);

        fetch('/cart/delete', {
            method: 'DELETE',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: params.toString()
        })
        .then(response => {
            if (!response.ok) throw new Error(`Error HTTP: ${response.status}`);
            return response.json();
        })
        .then(data => {
            $(`#item-${id}`).hide('slow', function () {
                $(this).remove();
                if (data.totalItems === 0 || $('.cart-item').length === 0) {
                    $('.cart-empty').removeClass('d-none');
                    $('.cart-summary a[href$="/checkout"]').addClass('disabled').attr('aria-disabled', 'true');
                }
            });

            $("#cart-total-badge").text(data.totalItems);
            $("#cart-total-price").text(formatEuro(data.totalCart));
        })
        .catch(error => console.error('Error al eliminar:', error));
    });
})();