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

    let capacityChart;
    let salesChart;
    let pizzaMixChart;
    let dailyRevenueChart;
    let latestStats;

    const setText = (id, value) => {
        const element = document.getElementById(id);
        if (element) {
            element.textContent = value;
        }
    };

    const setOrderFormAvailability = (available) => {
        const orderForm = document.getElementById("orderForm");
        const orderLimitNotice = document.getElementById("orderLimitNotice");
        const shouldDisable = Number(available) <= 0;

        orderLimitNotice?.classList.toggle("d-none", !shouldDisable);
        orderForm?.querySelectorAll("input, select, textarea, button").forEach((field) => {
            field.disabled = shouldDisable;
        });
    };

    const fitCanvas = (canvas) => {
        if (!canvas) {
            return;
        }
        const rect = canvas.getBoundingClientRect();
        const width = Math.max(320, Math.round(rect.width || canvas.clientWidth || 520));
        const height = Number(canvas.dataset.chartHeight ?? canvas.getAttribute("height") ?? 260);
        if (canvas.width !== width || canvas.height !== height) {
            canvas.width = width;
            canvas.height = height;
        }
    };

    const chartTextColor = () => (
        document.documentElement.getAttribute("data-bs-theme") === "light" ? "#2c211b" : "#fff8f0"
    );

    const drawFallbackText = (context, canvas, text) => {
        if (!canvas || !context) {
            return;
        }
        fitCanvas(canvas);
        context.clearRect(0, 0, canvas.width, canvas.height);
        context.fillStyle = chartTextColor();
        context.font = "700 16px Nunito, Arial, sans-serif";
        context.textAlign = "center";
        context.fillText(text, canvas.width / 2, canvas.height / 2);
    };

    const drawCapacityFallback = (canvas, used, available) => {
        if (!canvas) {
            return;
        }
        fitCanvas(canvas);
        const context = canvas.getContext("2d");
        const total = Math.max(used + available, 1);
        const centerX = canvas.width / 2;
        const centerY = canvas.height / 2;
        const radius = Math.min(canvas.width, canvas.height) * 0.32;
        const usedAngle = (used / total) * Math.PI * 2;

        context.clearRect(0, 0, canvas.width, canvas.height);
        context.beginPath();
        context.moveTo(centerX, centerY);
        context.arc(centerX, centerY, radius, -Math.PI / 2, -Math.PI / 2 + usedAngle);
        context.closePath();
        context.fillStyle = "#b9372a";
        context.fill();

        context.beginPath();
        context.moveTo(centerX, centerY);
        context.arc(centerX, centerY, radius, -Math.PI / 2 + usedAngle, Math.PI * 1.5);
        context.closePath();
        context.fillStyle = "#f1b53b";
        context.fill();

        context.fillStyle = chartTextColor();
        context.font = "700 14px Nunito, Arial, sans-serif";
        context.textAlign = "center";
        context.fillText(`${used} usados / ${available} libres`, centerX, canvas.height - 16);
    };

    const drawSalesFallback = (canvas, salesByPizza) => {
        if (!canvas) {
            return;
        }
        fitCanvas(canvas);
        const context = canvas.getContext("2d");
        if (!salesByPizza.length) {
            drawFallbackText(context, canvas, "Sin ventas confirmadas");
            return;
        }

        const maxQuantity = Math.max(...salesByPizza.map((item) => item.quantity), 1);
        const barWidth = Math.max(24, (canvas.width - 60) / salesByPizza.length - 12);
        const baseY = canvas.height - 34;
        context.clearRect(0, 0, canvas.width, canvas.height);
        context.fillStyle = chartTextColor();
        context.font = "700 12px Nunito, Arial, sans-serif";
        context.textAlign = "center";

        salesByPizza.forEach((item, index) => {
            const barHeight = (item.quantity / maxQuantity) * (canvas.height - 74);
            const x = 36 + index * (barWidth + 12);
            context.fillStyle = "#b9372a";
            context.fillRect(x, baseY - barHeight, barWidth, barHeight);
            context.fillStyle = chartTextColor();
            context.fillText(item.quantity, x + barWidth / 2, baseY - barHeight - 6);
            context.fillText(item.label.slice(0, 10), x + barWidth / 2, baseY + 18);
        });
    };

    const drawPizzaMixFallback = (canvas, pizzaSalesToday) => {
        drawCapacityFallback(
            canvas,
            pizzaSalesToday.reduce((total, item) => total + item.quantity, 0),
            0
        );
        const context = canvas?.getContext("2d");
        if (!canvas || !context) {
            return;
        }
        if (!pizzaSalesToday.length) {
            drawFallbackText(context, canvas, "Sin pizzas vendidas hoy");
            return;
        }
        context.fillStyle = chartTextColor();
        context.font = "700 13px Nunito, Arial, sans-serif";
        context.textAlign = "left";
        const total = pizzaSalesToday.reduce((sum, item) => sum + item.quantity, 0) || 1;
        pizzaSalesToday.forEach((item, index) => {
            const percent = Math.round((item.quantity / total) * 100);
            context.fillText(`${item.label}: ${percent}%`, 16, 24 + index * 20);
        });
    };

    const drawDailyRevenueFallback = (canvas, dailyRevenue) => {
        drawSalesFallback(canvas, dailyRevenue.map((item) => ({
            label: item.label.slice(5),
            quantity: item.revenue
        })));
    };

    const renderOrderStats = (stats) => {
        latestStats = stats;
        const used = stats.currentHourOrders ?? 0;
        const available = stats.remainingThisHour ?? 0;
        const salesByPizza = stats.pizzaSalesToday ?? [];
        const capacityCanvas = document.getElementById("capacityChart");
        const salesCanvas = document.getElementById("salesChart");

        setText("todayOrdersValue", stats.todayOrders ?? 0);
        setText("currentHourOrdersValue", used);
        setText("hourlyLimitValue", stats.hourlyLimit ?? 10);
        setText("remainingThisHourValue", available);
        setText("serviceOpenValue", stats.serviceOpen ? "Activo" : "Cerrado");
        setOrderFormAvailability(available);

        if (capacityChart) {
            capacityChart.data.datasets[0].data = [used, available];
            capacityChart.update();
        } else {
            drawCapacityFallback(capacityCanvas, used, available);
        }

        if (salesChart) {
            salesChart.data.labels = salesByPizza.map((item) => item.label);
            salesChart.data.datasets[0].data = salesByPizza.map((item) => item.quantity);
            salesChart.data.datasets[1].data = salesByPizza.map((item) => item.revenue);
            salesChart.update();
        } else {
            drawSalesFallback(salesCanvas, salesByPizza);
        }
    };

    const fetchOrderStats = async () => {
        const response = await fetch("/api/pedidos/estadisticas");
        if (!response.ok) {
            throw new Error("No fue posible cargar las estadisticas.");
        }
        return response.json();
    };

    const buildOrderCharts = async () => {
        const chartClient = window.Chart;
        const capacityCanvas = document.getElementById("capacityChart");
        const salesCanvas = document.getElementById("salesChart");
        const dailyReportForm = document.getElementById("dailyReportForm");
        const capacityChartImage = document.getElementById("capacityChartImage");
        const salesChartImage = document.getElementById("salesChartImage");

        if (!capacityCanvas || !salesCanvas) {
            return;
        }
        capacityCanvas.dataset.chartHeight = "260";
        salesCanvas.dataset.chartHeight = "280";

        dailyReportForm?.addEventListener("submit", () => {
            renderOrderStats(latestStats ?? {
                currentHourOrders: 0,
                remainingThisHour: 10,
                salesByPizza: []
            });
            if (capacityChartImage) {
                capacityChartImage.value = capacityCanvas.toDataURL("image/png");
            }
            if (salesChartImage) {
                salesChartImage.value = salesCanvas.toDataURL("image/png");
            }
        });

        try {
            const stats = await fetchOrderStats();
            const used = stats.currentHourOrders ?? 0;
            const available = stats.remainingThisHour ?? 0;
            const salesByPizza = stats.salesByPizza ?? [];

            if (chartClient) {
                capacityChart = new chartClient(capacityCanvas, {
                    type: "doughnut",
                    data: {
                        labels: ["Pedidos realizados", "Cupos disponibles"],
                        datasets: [{
                            data: [used, available],
                            backgroundColor: ["#b9372a", "#f1b53b"],
                            borderWidth: 0
                        }]
                    },
                    options: {
                        animation: false,
                        responsive: true,
                        plugins: {
                            legend: {
                                position: "bottom"
                            }
                        }
                    }
                });

                salesChart = new chartClient(salesCanvas, {
                    type: "bar",
                    data: {
                        labels: salesByPizza.map((item) => item.label),
                        datasets: [{
                            label: "Pizzas vendidas",
                            data: salesByPizza.map((item) => item.quantity),
                            backgroundColor: "#b9372a",
                            borderRadius: 8
                        }, {
                            label: "Ventas MXN",
                            data: salesByPizza.map((item) => item.revenue),
                            backgroundColor: "#f1b53b",
                            borderRadius: 8
                        }]
                    },
                    options: {
                        animation: false,
                        responsive: true,
                        scales: {
                            y: {
                                beginAtZero: true,
                                ticks: {
                                    precision: 0
                                }
                            }
                        },
                        plugins: {
                            legend: {
                                position: "bottom"
                            }
                        }
                    }
                });
            }

            renderOrderStats(stats);

            window.setInterval(async () => {
                try {
                    renderOrderStats(await fetchOrderStats());
                } catch (error) {
                    console.error("Error al actualizar estadisticas de pedidos:", error);
                }
            }, 8000);
        } catch (error) {
            console.error("Error al construir graficas de pedidos:", error);
        }
    };

    buildOrderCharts();

    const buildSalesReportCharts = async () => {
        const chartClient = window.Chart;
        const pizzaMixCanvas = document.getElementById("pizzaMixChart");
        const dailyRevenueCanvas = document.getElementById("dailyRevenueChart");
        const dailyReportForm = document.getElementById("dailyReportForm");
        const pizzaMixChartImage = document.getElementById("pizzaMixChartImage");
        const dailyRevenueChartImage = document.getElementById("dailyRevenueChartImage");

        if (!pizzaMixCanvas || !dailyRevenueCanvas) {
            return;
        }
        pizzaMixCanvas.dataset.chartHeight = "320";
        dailyRevenueCanvas.dataset.chartHeight = "320";

        const stats = await fetchOrderStats();
        const pizzaSalesToday = stats.pizzaSalesToday ?? [];
        const dailyRevenue = stats.dailyRevenue ?? [];

        if (chartClient) {
            pizzaMixChart = new chartClient(pizzaMixCanvas, {
                type: "doughnut",
                data: {
                    labels: pizzaSalesToday.map((item) => item.label),
                    datasets: [{
                        data: pizzaSalesToday.map((item) => item.quantity),
                        backgroundColor: ["#b9372a", "#f1b53b", "#198754", "#6f42c1", "#0dcaf0"],
                        borderWidth: 0
                    }]
                },
                options: {
                    animation: false,
                    responsive: true,
                    plugins: {
                        legend: {
                            position: "bottom"
                        }
                    }
                }
            });

            dailyRevenueChart = new chartClient(dailyRevenueCanvas, {
                type: "bar",
                data: {
                    labels: dailyRevenue.map((item) => item.label),
                    datasets: [{
                        label: "Ganancias MXN",
                        data: dailyRevenue.map((item) => item.revenue),
                        backgroundColor: "#b9372a",
                        borderRadius: 8
                    }]
                },
                options: {
                    animation: false,
                    responsive: true,
                    scales: {
                        y: {
                            beginAtZero: true
                        }
                    },
                    plugins: {
                        legend: {
                            position: "bottom"
                        }
                    }
                }
            });
        } else {
            drawPizzaMixFallback(pizzaMixCanvas, pizzaSalesToday);
            drawDailyRevenueFallback(dailyRevenueCanvas, dailyRevenue);
        }

        dailyReportForm?.addEventListener("submit", () => {
            if (!chartClient) {
                drawPizzaMixFallback(pizzaMixCanvas, pizzaSalesToday);
                drawDailyRevenueFallback(dailyRevenueCanvas, dailyRevenue);
            }
            if (pizzaMixChartImage) {
                pizzaMixChartImage.value = pizzaMixCanvas.toDataURL("image/png");
            }
            if (dailyRevenueChartImage) {
                dailyRevenueChartImage.value = dailyRevenueCanvas.toDataURL("image/png");
            }
        });
    };

    buildSalesReportCharts().catch((error) => {
        console.error("Error al construir reporte de ventas:", error);
    });

    const downloadPdf = async (response, fallbackName) => {
        const blob = await response.blob();
        const disposition = response.headers.get("Content-Disposition") ?? "";
        const filenameMatch = disposition.match(/filename="?([^"]+)"?/);
        const filename = filenameMatch?.[1] ?? fallbackName;
        const url = URL.createObjectURL(blob);
        const link = document.createElement("a");
        link.href = url;
        link.download = filename;
        document.body.appendChild(link);
        link.click();
        link.remove();
        URL.revokeObjectURL(url);
    };

    document.querySelectorAll(".payment-form").forEach((form) => {
        form.addEventListener("submit", async (event) => {
            event.preventDefault();
            const paymentPanel = document.getElementById("paymentPanel");
            const submitButton = form.querySelector("button[type='submit']");
            const totalText = paymentPanel?.querySelector(".payment-header strong")?.textContent?.trim() ?? "";
            const summaryRows = Array.from(paymentPanel?.querySelectorAll(".payment-summary div") ?? [])
                .map((row) => ({
                    label: row.querySelector("dt")?.textContent?.trim() ?? "",
                    value: row.querySelector("dd")?.textContent?.replace(/\s+/g, " ").trim() ?? ""
                }));
            submitButton.disabled = true;
            submitButton.textContent = "Procesando pago...";

            try {
                const response = await fetch(form.action, {
                    method: "POST"
                });

                if (!response.ok) {
                    throw new Error("No fue posible procesar el pago.");
                }

                await downloadPdf(response, "ticket-pedido.pdf");
                paymentPanel?.classList.add("is-paid");
                if (paymentPanel) {
                    paymentPanel.innerHTML = `
                        <div class="payment-header">
                            <div>
                                <span class="payment-kicker">Pago realizado</span>
                                <h3>Orden confirmada</h3>
                            </div>
                            <strong>${totalText}</strong>
                        </div>
                        <dl class="payment-summary">
                            ${summaryRows.map((row) => `
                                <div>
                                    <dt>${row.label}</dt>
                                    <dd>${row.value}</dd>
                                </div>
                            `).join("")}
                        </dl>
                        <div class="payment-status">El ticket PDF fue descargado y este pedido ya no puede pagarse otra vez.</div>
                    `;
                }
                renderOrderStats(await fetchOrderStats());
            } catch (error) {
                console.error("Error al procesar el pago:", error);
                submitButton.disabled = false;
                submitButton.textContent = "Realizar pago";
                paymentPanel?.insertAdjacentHTML("afterbegin",
                    '<div class="alert alert-danger">No se pudo procesar el pago. Revisa el estado del pedido.</div>');
            }
        });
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
