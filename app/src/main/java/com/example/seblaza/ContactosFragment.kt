package com.example.seblaza

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import com.google.firebase.firestore.FirebaseFirestore
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker


class ContactosFragment : Fragment() {

    private var map: MapView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext().applicationContext
        val prefs = ctx.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)

        // User-Agent completo para evitar bloqueos 403 por politicas de servidores
        val userAgent = "Mozilla/5.0 (Android; Mobile; rv:120.0) Gecko/120.0 Firefox/120.0 SeblazaApp/1.0"
        prefs.edit { putString("osmdroid.userAgent", userAgent) }

        Configuration.getInstance().load(ctx, prefs)
        Configuration.getInstance().userAgentValue = userAgent

        // Borrar cache en disco de azulejos anteriores que guardaron la imagen de error 403
        try {
            val tileCache = Configuration.getInstance().osmdroidTileCache
            if (tileCache.exists()) {
                tileCache.deleteRecursively()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_contactos, container, false)
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Fuente de azulejos (basemap) abierta y 100% gratuita de OpenStreetMap France, sin requerir API Key
        val osmTileSource = XYTileSource(
            "OpenStreetMapFR",
            0, 19, 256, ".png",
            arrayOf(
                "https://a.tile.openstreetmap.fr/osmfr/",
                "https://b.tile.openstreetmap.fr/osmfr/",
                "https://c.tile.openstreetmap.fr/osmfr/"
            )
        )

        map = view.findViewById(R.id.map)
        map?.setTileSource(osmTileSource)
        map?.setMultiTouchControls(true)
        map?.tileProvider?.clearTileCache()

        // Permitir arrastrar y desplazar el mapa libremente aunque esté dentro de un ScrollView
        map?.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    v.parent.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_UP -> {
                    v.performClick()
                    v.parent.requestDisallowInterceptTouchEvent(false)
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.parent.requestDisallowInterceptTouchEvent(false)
                }
            }
            false
        }

        val punto = GeoPoint(-12.0435, -77.1065)
        map?.controller?.setZoom(16.0)
        map?.controller?.setCenter(punto)

        val marcador = Marker(map)
        marcador.position = punto
        marcador.title = "SEBLAZA"
        marcador.snippet = "Av. Argentina - Callao)"
        map?.overlays?.add(marcador)


        //datos de los editText

        val nomCompleto=view.findViewById<EditText>(R.id.txtNombre)
        val correo=view.findViewById<EditText>(R.id.txtCorreo)
        val celular=view.findViewById<EditText>(R.id.txtCelular)
        val asunto=view.findViewById<EditText>(R.id.txtAsunto)
        val mensaje=view.findViewById<EditText>(R.id.txtMensaje)
        val enviar=view.findViewById<Button>(R.id.btnEnviarMensaje)
        val limpiar=view.findViewById<Button>(R.id.btnLimpiar)

        val db= FirebaseFirestore.getInstance()
        val contexto=requireContext().applicationContext

        enviar.setOnClickListener {
            val nomCompletoTexto=nomCompleto.text.toString().trim()
            val correoTexto=correo.text.toString().trim()
            val celularTexto=celular.text.toString().trim()
            val asuntoTexto=asunto.text.toString().trim()
            val mensajeTexto=mensaje.text.toString().trim()

            if (nomCompletoTexto.isEmpty() || correoTexto.isEmpty()
                || celularTexto.isEmpty() || asuntoTexto.isEmpty() || mensajeTexto.isEmpty()){
                Toast.makeText(contexto,
                    "Completa correctamente los campos",
                    Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val datos= hashMapOf(
                "nombreCompleto" to nomCompletoTexto,
                "correo" to correoTexto,
                "celular" to celularTexto,
                "asunto" to asuntoTexto,
                "mensaje" to mensajeTexto
            )
            enviar.isEnabled=false

            //conexion
            db.collection("contactos")
                .add(datos)
                .addOnSuccessListener {
                    Toast.makeText(
                        contexto,
                        "Datos guardados correctamente",
                        Toast.LENGTH_SHORT
                    ).show()
                    nomCompleto.text.clear()
                    correo.text.clear()
                    celular.text.clear()
                    asunto.text.clear()
                    mensaje.text.clear()
                    nomCompleto.requestFocus()
                }
                .addOnFailureListener { error ->
                    Toast.makeText(
                        contexto,
                        "Error: ${error.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .addOnCompleteListener {
                    enviar.isEnabled=true
                }


        }


        limpiar.setOnClickListener {
            nomCompleto.text.clear()
            correo.text.clear()
            celular.text.clear()
            correo.text.clear()
            asunto.text.clear()
            mensaje.text.clear()
            nomCompleto.requestFocus()
        }

    }

    override fun onResume() {
        super.onResume()
        map?.onResume()
    }

    override fun onPause() {
        super.onPause()
        map?.onPause()
    }

}