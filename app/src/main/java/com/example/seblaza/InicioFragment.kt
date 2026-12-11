package com.example.seblaza

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView

// TODO: Rename parameter arguments, choose names that match
// the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
private const val ARG_PARAM1 = "param1"
private const val ARG_PARAM2 = "param2"

/**
 * A simple [Fragment] subclass.
 * Use the [InicioFragment.newInstance] factory method to
 * create an instance of this fragment.
 */
class InicioFragment : Fragment() {
    // TODO: Rename and change types of parameters
    private var param1: String? = null
    private var param2: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            param1 = it.getString(ARG_PARAM1)
            param2 = it.getString(ARG_PARAM2)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_inicio, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<Button>(R.id.btnClimaReintentar).setOnClickListener { cargarClima(true) }
        cargarClima(false)
    }

    private fun cargarClima(forzar: Boolean) {
        val vista = view ?: return
        val datos = vista.findViewById<View>(R.id.layoutClimaDatos)
        val estado = vista.findViewById<TextView>(R.id.txtClimaEstado)
        val reintentar = vista.findViewById<Button>(R.id.btnClimaReintentar)

        datos.visibility = View.GONE
        reintentar.visibility = View.GONE
        estado.visibility = View.VISIBLE
        estado.text = "Cargando clima…"

        ClimaService.obtener(forzar) { resultado ->
            // El usuario pudo salir de la pantalla mientras se consultaba
            val actual = view ?: return@obtener
            val clima = resultado.getOrNull()
            if (clima == null) {
                estado.text = ClimaService.mensajeDeError(resultado.exceptionOrNull() ?: return@obtener)
                reintentar.visibility = View.VISIBLE
                return@obtener
            }
            actual.findViewById<TextView>(R.id.txtClimaTemperatura).text = "${clima.temperatura}°"
            actual.findViewById<TextView>(R.id.txtClimaDescripcion).text = clima.descripcion
            actual.findViewById<TextView>(R.id.txtClimaSensacion).text = "${clima.sensacion}°C"
            actual.findViewById<TextView>(R.id.txtClimaHumedad).text = "${clima.humedad}%"
            actual.findViewById<TextView>(R.id.txtClimaViento).text = "${clima.viento} km/h"
            actual.findViewById<ImageView>(R.id.imgClimaIcono).setImageBitmap(clima.icono)
            estado.visibility = View.GONE
            datos.visibility = View.VISIBLE
        }
    }

    companion object {
        /**
         * Use this factory method to create a new instance of
         * this fragment using the provided parameters.
         *
         * @param param1 Parameter 1.
         * @param param2 Parameter 2.
         * @return A new instance of fragment InicioFragment.
         */
        // TODO: Rename and change types and number of parameters
        @JvmStatic
        fun newInstance(param1: String, param2: String) =
            InicioFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_PARAM1, param1)
                    putString(ARG_PARAM2, param2)
                }
            }
    }
}