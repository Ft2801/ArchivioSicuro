package com.archiviosicuro.app.ui.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.archiviosicuro.app.R

class ColorAdapter(
    private val colors: List<String>,
    private var selectedColor: String,
    private val onColorSelected: (String) -> Unit
) : RecyclerView.Adapter<ColorAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val colorView: View = view.findViewById(R.id.colorView)
        val ivCheck: ImageView = view.findViewById(R.id.ivCheck)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_color, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val color = colors[position]
        holder.colorView.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(color))
            setStroke(3, Color.parseColor("#44000000"))
        }
        holder.ivCheck.visibility = if (color == selectedColor) View.VISIBLE else View.GONE
        holder.itemView.setOnClickListener {
            val old = selectedColor
            selectedColor = color
            onColorSelected(color)
            val oldIdx = colors.indexOf(old)
            if (oldIdx >= 0) notifyItemChanged(oldIdx)
            notifyItemChanged(position)
        }
    }

    override fun getItemCount() = colors.size
}