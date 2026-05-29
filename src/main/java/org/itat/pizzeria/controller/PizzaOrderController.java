package org.itat.pizzeria.controller;

import org.itat.pizzeria.model.PizzaOrder;
import org.itat.pizzeria.service.OrderStats;
import org.itat.pizzeria.service.PdfReportService;
import org.itat.pizzeria.service.PizzaOrderService;
import org.itat.pizzeria.service.PizzaOrderService.OrderRequestException;
import org.itat.pizzeria.service.SalesReportData;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

@Controller
public class PizzaOrderController {

    private final PizzaOrderService pizzaOrderService;
    private final PdfReportService pdfReportService;

    public PizzaOrderController(PizzaOrderService pizzaOrderService, PdfReportService pdfReportService) {
        if (pizzaOrderService == null || pdfReportService == null) {
            throw new IllegalArgumentException("Los servicios de pedidos y PDF no pueden ser nulos.");
        }
        this.pizzaOrderService = pizzaOrderService;
        this.pdfReportService = pdfReportService;
    }

    @GetMapping("/pedidos")
    public String orders(Model model) {
        if (!model.containsAttribute("pizzaOrder")) {
            model.addAttribute("pizzaOrder", new PizzaOrder());
        }
        model.addAttribute("orderStats", pizzaOrderService.getStats());
        return "pedidos";
    }

    @GetMapping("/reporte-ventas")
    public String salesReport(Model model) {
        model.addAttribute("reportData", pizzaOrderService.getSalesReportData());
        return "reporte-ventas";
    }

    @PostMapping("/pedidos")
    public String prepareOrder(@Valid @ModelAttribute("pizzaOrder") PizzaOrder pizzaOrder,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (pizzaOrder == null || bindingResult == null || redirectAttributes == null) {
            throw new IllegalArgumentException("Los datos del pedido, validacion y redireccion son obligatorios.");
        }
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.pizzaOrder",
                    bindingResult);
            redirectAttributes.addFlashAttribute("pizzaOrder", pizzaOrder);
            redirectAttributes.addFlashAttribute("orderError",
                    "Revisa los campos del pedido antes de enviarlo.");
            return "redirect:/pedidos";
        }

        try {
            PizzaOrder savedOrder = pizzaOrder.getId() == null || pizzaOrder.getId().isBlank()
                    ? pizzaOrderService.prepareOrder(pizzaOrder)
                    : pizzaOrderService.updatePendingOrder(pizzaOrder.getId(), pizzaOrder);
            redirectAttributes.addFlashAttribute("paymentOrder", savedOrder);
            redirectAttributes.addFlashAttribute("paymentTotal", pizzaOrderService.calculateTotal(savedOrder));
            redirectAttributes.addFlashAttribute("orderSuccess",
                    "Pedido listo para pago. Aun puedes editarlo o cancelarlo antes de confirmar.");
        } catch (OrderRequestException exception) {
            redirectAttributes.addFlashAttribute("pizzaOrder", pizzaOrder);
            redirectAttributes.addFlashAttribute("orderError", exception.getMessage());
        }

        return "redirect:/pedidos";
    }

    @PostMapping("/pedidos/{orderId}/pagar")
    public Object payOrder(@PathVariable String orderId, RedirectAttributes redirectAttributes) {
        return payOrderAndBuildTicket(orderId, redirectAttributes);
    }

    @GetMapping("/pedidos/{orderId}/pagar")
    public Object payOrderFromLink(@PathVariable String orderId, RedirectAttributes redirectAttributes) {
        return payOrderAndBuildTicket(orderId, redirectAttributes);
    }

    private Object payOrderAndBuildTicket(String orderId, RedirectAttributes redirectAttributes) {
        try {
            PizzaOrder paidOrder = pizzaOrderService.confirmPayment(orderId);
            byte[] ticketPdf = pdfReportService.buildTicket(paidOrder);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=ticket-pedido-" + paidOrder.getId() + ".pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(ticketPdf);
        } catch (OrderRequestException exception) {
            PizzaOrder pendingOrder = pizzaOrderService.findOrder(orderId);
            redirectAttributes.addFlashAttribute("paymentOrder", pendingOrder);
            redirectAttributes.addFlashAttribute("paymentTotal", pizzaOrderService.calculateTotal(pendingOrder));
            redirectAttributes.addFlashAttribute("orderError", exception.getMessage());
        }
        return "redirect:/pedidos";
    }

    @PostMapping("/reportes/diario")
    @ResponseBody
    public ResponseEntity<byte[]> downloadDailyReport(
            @RequestParam(name = "pizzaMixChartImage", required = false) String pizzaMixChartImage,
            @RequestParam(name = "dailyRevenueChartImage", required = false) String dailyRevenueChartImage) {
        byte[] reportPdf = pdfReportService.buildDailyReport(pizzaMixChartImage, dailyRevenueChartImage);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=reporte-diario-pizzeria.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(reportPdf);
    }

    @PostMapping("/pedidos/{orderId}/editar")
    public String editOrder(@PathVariable String orderId, RedirectAttributes redirectAttributes) {
        return sendPendingOrderToEdit(orderId, redirectAttributes);
    }

    @GetMapping("/pedidos/{orderId}/editar")
    public String editOrderFromLink(@PathVariable String orderId, RedirectAttributes redirectAttributes) {
        return sendPendingOrderToEdit(orderId, redirectAttributes);
    }

    private String sendPendingOrderToEdit(String orderId, RedirectAttributes redirectAttributes) {
        PizzaOrder pendingOrder = pizzaOrderService.findOrder(orderId);
        redirectAttributes.addFlashAttribute("pizzaOrder", pendingOrder);
        redirectAttributes.addFlashAttribute("orderSuccess",
                "Puedes ajustar el pedido pendiente y volver a enviarlo a pago.");
        return "redirect:/pedidos";
    }

    @PostMapping("/pedidos/{orderId}/cancelar")
    public String cancelOrder(@PathVariable String orderId, RedirectAttributes redirectAttributes) {
        return cancelPendingOrder(orderId, redirectAttributes);
    }

    @GetMapping("/pedidos/{orderId}/cancelar")
    public String cancelOrderFromLink(@PathVariable String orderId, RedirectAttributes redirectAttributes) {
        return cancelPendingOrder(orderId, redirectAttributes);
    }

    private String cancelPendingOrder(String orderId, RedirectAttributes redirectAttributes) {
        try {
            pizzaOrderService.cancelPendingOrder(orderId);
            redirectAttributes.addFlashAttribute("orderSuccess",
                    "Pedido pendiente cancelado y eliminado de MongoDB.");
        } catch (OrderRequestException exception) {
            redirectAttributes.addFlashAttribute("orderError", exception.getMessage());
        }
        return "redirect:/pedidos";
    }

    @GetMapping("/api/pedidos/estadisticas")
    @ResponseBody
    public ResponseEntity<OrderStats> getOrderStats() {
        return ResponseEntity.ok(pizzaOrderService.getStats());
    }
}
