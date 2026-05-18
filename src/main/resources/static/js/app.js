document.addEventListener("DOMContentLoaded", () => {
    const html = document.documentElement;
    const themeToggle = document.getElementById("themeToggle");
    const savedTheme = localStorage.getItem("theme");

    if (savedTheme) {
        html.setAttribute("data-bs-theme", savedTheme);
        themeToggle.textContent = savedTheme === "dark" ? "Modo claro" : "Modo oscuro";
    }

    themeToggle?.addEventListener("click", () => {
        const nextTheme = html.getAttribute("data-bs-theme") === "dark" ? "light" : "dark";
        html.setAttribute("data-bs-theme", nextTheme);
        localStorage.setItem("theme", nextTheme);
        themeToggle.textContent = nextTheme === "dark" ? "Modo claro" : "Modo oscuro";
    });

    const routeButton = document.getElementById("routeButton");
    const routeStatus = document.getElementById("routeStatus");
    const destination = {
        lat: 20.056082,
        lon: -99.197469
    };

    routeButton?.addEventListener("click", () => {
        if (!navigator.geolocation) {
            routeStatus.textContent = "Tu navegador no soporta geolocalizacion.";
            return;
        }

        routeStatus.textContent = "Obteniendo tu ubicacion actual...";
        navigator.geolocation.getCurrentPosition(
            (position) => {
                const originLat = position.coords.latitude;
                const originLon = position.coords.longitude;
                const routeUrl = `https://www.openstreetmap.org/directions?engine=fossgis_osrm_car&route=${originLat}%2C${originLon}%3B${destination.lat}%2C${destination.lon}`;
                routeStatus.textContent = "Abriendo la ruta en OpenStreetMap.";
                window.open(routeUrl, "_blank");
            },
            () => {
                routeStatus.textContent = "No fue posible obtener tu ubicacion. Verifica los permisos del navegador.";
            }
        );
    });

    const contactForm = document.getElementById("contactForm");
    const contactStatus = document.getElementById("contactStatus");
    const contactDebug = document.getElementById("contactDebug");

    const updateContactStatus = (message, isError = false) => {
        if (!contactStatus) {
            return;
        }
        contactStatus.textContent = message;
        contactStatus.classList.toggle("text-danger", isError);
        contactStatus.classList.toggle("text-success", !isError);
    };

    const updateContactDebug = (message, isError = false) => {
        if (!contactDebug) {
            return;
        }
        contactDebug.textContent = message;
        contactDebug.classList.remove("d-none");
        contactDebug.classList.toggle("border", true);
        contactDebug.classList.toggle("border-danger", isError);
        contactDebug.classList.toggle("border-success", !isError);
    };

    const formatEmailJsError = (error) => {
        if (!error) {
            return "Error desconocido.";
        }

        if (typeof error === "string") {
            return error;
        }

        const parts = [];
        if (error.status) {
            parts.push(`status=${error.status}`);
        }
        if (error.text) {
            parts.push(`text=${error.text}`);
        }
        if (error.message) {
            parts.push(`message=${error.message}`);
        }

        if (parts.length > 0) {
            return parts.join(" | ");
        }

        try {
            return JSON.stringify(error, null, 2);
        } catch (_jsonError) {
            return "No fue posible serializar el error.";
        }
    };

    // Requiere: PUBLIC KEY de EmailJS.
    const emailJsPublicKey = "lgMNjYlEv4BER34Jz";
    // Requiere: SERVICE ID de EmailJS.
    const emailJsServiceId = "service_b1b50qf";
    // Requiere: TEMPLATE ID de EmailJS.
    const emailJsTemplateId = "template_qklh2y2";
    const emailJsPlaceholderValues = [
        "COLOCA_AQUI_TU_PUBLIC_KEY",
        "COLOCA_AQUI_TU_SERVICE_ID",
        "COLOCA_AQUI_TU_TEMPLATE_ID"
    ];
    const isEmailJsConfigured = !emailJsPlaceholderValues.includes(emailJsPublicKey)
        && !emailJsPlaceholderValues.includes(emailJsServiceId)
        && !emailJsPlaceholderValues.includes(emailJsTemplateId);
    const emailJsClient = window.emailjs;

    if (emailJsClient && isEmailJsConfigured) {
        emailJsClient.init({
            publicKey: emailJsPublicKey
        });
        console.info("EmailJS inicializado correctamente.");
        updateContactStatus("EmailJS configurado. Tu mensaje esta listo para enviarse.");
        updateContactDebug("EmailJS inicializado correctamente.");
    } else {
        console.warn("EmailJS no esta disponible o faltan credenciales.");
        updateContactStatus("Revisa la configuracion de EmailJS antes de enviar.", true);
        updateContactDebug("EmailJS no se inicializo. Verifica libreria y credenciales.", true);
    }

    contactForm?.addEventListener("submit", async (event) => {
        event.preventDefault();
        console.info("Intentando enviar formulario de contacto...");

        if (!emailJsClient) {
            console.error("La libreria de EmailJS no se cargo en la pagina.");
            updateContactStatus("No se cargo la libreria de EmailJS en la pagina.", true);
            updateContactDebug("window.emailjs es undefined. La libreria no llego al navegador.", true);
            return;
        }

        if (!isEmailJsConfigured) {
            console.error("Faltan credenciales de EmailJS.");
            updateContactStatus("Falta configurar la public key, service id y template id de EmailJS.", true);
            updateContactDebug("Alguna credencial sigue con placeholder.", true);
            return;
        }

        try {
            updateContactStatus("Enviando mensaje...");
            updateContactDebug("Enviando formulario a EmailJS...");
            const response = await emailJsClient.sendForm(emailJsServiceId, emailJsTemplateId, contactForm);
            console.info("EmailJS respondio correctamente:", response);
            updateContactStatus("Mensaje enviado correctamente.");
            updateContactDebug(`Respuesta correcta: status=${response.status} | text=${response.text || "OK"}`);
            contactForm.reset();
        } catch (error) {
            console.error("Error al enviar con EmailJS:", error);
            const formattedError = formatEmailJsError(error);
            updateContactStatus("No se pudo enviar el mensaje. Revisa el detalle mostrado abajo.", true);
            updateContactDebug(`Error EmailJS: ${formattedError}`, true);
        }
    });
});
