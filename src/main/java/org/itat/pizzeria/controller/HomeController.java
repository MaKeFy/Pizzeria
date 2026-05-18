package org.itat.pizzeria.controller;

import org.itat.pizzeria.model.PizzaOrder;
import org.itat.pizzeria.service.PizzaOrderService;
import org.itat.pizzeria.model.UserRegistration;
import org.itat.pizzeria.service.UserRegistrationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

@Controller
public class HomeController {

    private final UserRegistrationService userRegistrationService;
    private final PizzaOrderService pizzaOrderService;

    /**
     * Crea el controlador principal con el servicio de registro requerido.
     *
     * @param userRegistrationService servicio encargado de guardar registros.
     */
    public HomeController(UserRegistrationService userRegistrationService, PizzaOrderService pizzaOrderService) {
        this.userRegistrationService = userRegistrationService;
        this.pizzaOrderService = pizzaOrderService;
    }

    /**
     * Muestra la pagina principal y prepara el objeto usado por el formulario.
     *
     * @param model modelo de Spring MVC donde se agregan los atributos de la vista.
     * @return nombre de la plantilla que renderiza la pagina principal.
     * @exception IllegalArgumentException si el modelo recibido es nulo.
     */
    @GetMapping("/")
    public String home(Model model) {
        if (model == null) {
            throw new IllegalArgumentException("El modelo no puede ser nulo.");
        }
        if (!model.containsAttribute("userRegistration")) {
            model.addAttribute("userRegistration", new UserRegistration());
        }
        if (!model.containsAttribute("pizzaOrder")) {
            model.addAttribute("pizzaOrder", new PizzaOrder());
        }
        model.addAttribute("orderStats", pizzaOrderService.getStats());
        return "index";
    }

    /**
     * Procesa el formulario de registro y redirige a la pagina principal con el
     * resultado de la operacion.
     *
     * @param userRegistration datos capturados desde el formulario.
     * @param bindingResult resultado de la validacion del formulario.
     * @param redirectAttributes atributos temporales enviados durante la redireccion.
     * @return ruta de redireccion despues de validar o guardar el registro.
     * @exception IllegalArgumentException si alguno de los argumentos requeridos es
     *                                    nulo.
     */
    @PostMapping("/registro")
    public String registerUser(@Valid @ModelAttribute("userRegistration") UserRegistration userRegistration,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (userRegistration == null || bindingResult == null || redirectAttributes == null) {
            throw new IllegalArgumentException("Los datos del formulario, validacion y redireccion son obligatorios.");
        }
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.userRegistration",
                    bindingResult);
            redirectAttributes.addFlashAttribute("userRegistration", userRegistration);
            redirectAttributes.addFlashAttribute("registrationError",
                    "Revisa los campos del formulario antes de registrarte.");
            return "redirect:/";
        }

        userRegistrationService.register(userRegistration);
        redirectAttributes.addFlashAttribute("registrationSuccess",
                "Tu registro fue guardado correctamente en MongoDB.");
        return "redirect:/";
    }
}
