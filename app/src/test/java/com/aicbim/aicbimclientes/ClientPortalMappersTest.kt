package com.aicbim.aicbimclientes

import com.aicbim.aicbimclientes.data.mapper.ClientPortalMappers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClientPortalMappersTest {

    private val publicacionJson = """
        {
          "id": "11111111-1111-1111-1111-111111111111",
          "solicitud_id": "22222222-2222-2222-2222-222222222222",
          "cliente_id": "33333333-3333-3333-3333-333333333333",
          "titulo": "Modelado BIM - Hospital",
          "cliente_estado": null,
          "publicado_en": "2026-11-26T10:00:00Z",
          "snapshot_json": "{\"tipo\":\"cotizacion\",\"precio_unitario\":25800,\"subtotal\":25800,\"igv\":4644,\"total\":30444,\"mensaje\":\"Vigente por 15 d\u00edas\",\"archivos\":[{\"nombre\":\"alcance.pdf\",\"ruta_storage\":\"/solicitudes/222/archivo.pdf\",\"bucket\":\"entregables\"}]}"
        }
    """.trimIndent()

    @Test
    fun `publicacion cotizacion se mapea desde snapshot inmutable`() {
        val row = ClientPortalMappers.jsonObjects(publicacionJson).single()
        val publicacion = ClientPortalMappers.publicacion(row)

        assertNotNull(publicacion)
        assertEquals(30444.0, publicacion!!.cotizacion.total)
        assertEquals(4644.0, publicacion.cotizacion.igv)
        assertEquals("cotizacion", publicacion.cotizacion.tipo)
        assertTrue(publicacion.esTipoCotizacion)
        assertFalse(publicacion.estaAnulada)
        assertEquals("PENDIENTE", publicacion.respuestaCliente)
        assertEquals("alcance.pdf", publicacion.archivos.single().nombre)
        assertEquals("solicitudes/222/archivo.pdf", publicacion.archivos.single().rutaStorage)
        assertEquals("entregables", publicacion.archivos.single().bucket)
    }

    @Test
    fun `publicacion anulada y respondida se detecta para bloquear acciones`() {
        val json = publicacionJson.replace(
            "\"cliente_estado\": null",
            "\"cliente_estado\": \"ACEPTADA\", \"anulado_en\": \"2026-11-26T12:00:00Z\""
        )
        val publicacion = ClientPortalMappers.publicacion(ClientPortalMappers.jsonObjects(json).single())!!

        assertTrue(publicacion.estaAnulada)
        assertEquals("ACEPTADA", publicacion.respuestaCliente)
    }

    @Test
    fun `solicitud cliente y notificacion se mapean con nombres alternativos`() {
        val solicitud = ClientPortalMappers.solicitud(
            ClientPortalMappers.jsonObjects(
                """{"id":"s1","titulo":"Obra","estado":"PENDIENTE_PRECIO","cantidad":4500,"creado_en":"2026-11-26"}"""
            ).single()
        )!!
        val cliente = ClientPortalMappers.cliente(
            ClientPortalMappers.jsonObjects(
                """{"id":"c1","auth_user_id":"u1","razon_social":"ACSA","client_type":"empresa"}"""
            ).single()
        )!!
        val notificacion = ClientPortalMappers.notificacion(
            ClientPortalMappers.jsonObjects(
                """{"id":"n1","evento":"COTIZACION_PUBLICADA","titulo":"Nueva cotización","deep_link":"aicbim://publicaciones/p1"}"""
            ).single()
        )!!

        assertEquals(4500.0, solicitud.cantidad)
        assertEquals("PENDIENTE_PRECIO", solicitud.estado)
        assertEquals("c1", cliente.id)
        assertEquals("u1", cliente.authUserId)
        assertEquals("ACSA", cliente.nombre)
        assertEquals("COTIZACION_PUBLICADA", notificacion.evento)
        assertEquals("p1", ClientPortalMappers.publicationId(notificacion.deepLink))
        assertFalse(notificacion.leida)
    }

    @Test
    fun `flags booleanos de anulacion y lectura se respetan`() {
        val publicacion = ClientPortalMappers.publicacion(
            ClientPortalMappers.jsonObjects(
                """{"id":"p1","titulo":"Cotización","anulada":true,"cliente_respondido":true}"""
            ).single()
        )!!
        val notificacion = ClientPortalMappers.notificacion(
            ClientPortalMappers.jsonObjects(
                """{"id":"n1","titulo":"Aviso","leida":true,"deep_link":"aicbim://publicaciones/p1?origen=push"}"""
            ).single()
        )!!

        assertTrue(publicacion.estaAnulada)
        assertEquals("RESPONDIDA", publicacion.respuestaCliente)
        assertTrue(notificacion.leida)
        assertEquals("p1", ClientPortalMappers.publicationId(notificacion.deepLink))
        assertNull(ClientPortalMappers.publicationId("aicbim://publicaciones/"))
    }

    @Test
    fun `cantidad con sufijo y comas se parsea sin caer en uno`() {
        assertEquals(4500.0, ClientPortalMappers.parseCantidad("4,500 m²"), 0.0)
        assertEquals(1250.5, ClientPortalMappers.parseCantidad("1,250.5 m2"), 0.0)
        assertEquals(1.0, ClientPortalMappers.parseCantidad("texto"), 0.0)
    }
}
