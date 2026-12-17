package com.almastock.movil.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almastock.movil.datos.Proveedor

@Composable
internal fun PantallaProveedores(estado: EstadoUi, vm: InventarioViewModel) = Lista {
    item {
        Volver { vm.irA(Seccion.MAS) }
        Encabezado("Proveedores", "Quién abastece cada producto de la bodega")
    }
    item { BotonPrimario("+ Nuevo proveedor") { vm.abrirFormulario(Formulario.ProveedorForm(null)) } }
    if (estado.proveedores.isEmpty()) item { Vacio("Aún no hay proveedores") }
    items(estado.proveedores, key = { it.id ?: 0L }) { p ->
        Tarjeta(Modifier.fillMaxWidth().clickable { vm.abrirFormulario(Formulario.ProveedorForm(p)) }) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.nombre, fontWeight = FontWeight.SemiBold, color = Colores.Texto)
                    Text("NIT ${p.documento} · ${p.telefono}", color = Colores.TextoSuave, fontSize = 12.sp)
                    if (!p.email.isNullOrBlank()) Text(p.email, color = Colores.TextoSuave, fontSize = 12.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${estado.productosDe(p.id)}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Colores.Texto)
                    Text("productos", color = Colores.TextoSuave, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
internal fun PantallaProveedorForm(original: Proveedor?, estado: EstadoUi, vm: InventarioViewModel) {
    var nombre by remember { mutableStateOf(original?.nombre.orEmpty()) }
    var documento by remember { mutableStateOf(original?.documento.orEmpty()) }
    var telefono by remember { mutableStateOf(original?.telefono.orEmpty()) }
    var email by remember { mutableStateOf(original?.email.orEmpty()) }
    var direccion by remember { mutableStateOf(original?.direccion.orEmpty()) }
    val productos = original?.let { estado.productosDe(it.id) } ?: 0

    Lista {
        item {
            Volver { vm.abrirFormulario(null) }
            Encabezado(if (original == null) "Nuevo proveedor" else "Editar proveedor", "Datos de contacto")
        }
        item {
            Tarjeta(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Campo("Empresa", nombre, { nombre = it }, marcador = "Distribuidora ABC")
                    Campo("NIT", documento, { documento = it }, marcador = "900123456-7")
                    Campo("Teléfono", telefono, { telefono = it }, teclado = KeyboardType.Phone)
                    Campo("Correo (opcional)", email, { email = it }, teclado = KeyboardType.Email)
                    Campo("Dirección", direccion, { direccion = it })
                    Spacer(Modifier.height(10.dp))
                    BotonPrimario(if (original == null) "Agregar proveedor" else "Guardar cambios", enabled = !estado.cargando) {
                        vm.guardarProveedor(Proveedor(
                            id = original?.id, nombre = nombre.trim(), documento = documento.trim(),
                            telefono = telefono.trim(), direccion = direccion.trim(),
                            email = email.trim().ifBlank { null }))
                    }
                }
            }
        }
        if (original != null) item {
            if (productos == 0) {
                BotonSecundario("Eliminar proveedor", color = Colores.Rojo, modifier = Modifier.fillMaxWidth()) {
                    vm.eliminarProveedor(original)
                }
            } else {
                Text("Tiene $productos producto(s) asociados, por eso no se puede eliminar.",
                    color = Colores.TextoSuave, fontSize = 12.sp)
            }
        }
    }
}
