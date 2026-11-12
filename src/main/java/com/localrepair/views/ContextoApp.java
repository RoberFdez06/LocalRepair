package com.localrepair.views;

import com.localrepair.controllers.AdminController;
import com.localrepair.controllers.AuthController;
import com.localrepair.controllers.ClienteController;
import com.localrepair.controllers.GeneralController;
import com.localrepair.controllers.ProfesionalController;

/** Agrupa los cinco controladores. Es lo unico que las vistas conocen de la aplicacion. */
public record ContextoApp(AuthController auth, ClienteController cliente, ProfesionalController profesional,
                          AdminController admin, GeneralController general) {
}
