package com.example.erpmobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.erpmobile.R
import com.example.erpmobile.data.model.Organization

class OrganizationAdapter(
    private val organizations: List<Organization>,
    private val onLoginClick: (Organization) -> Unit
) : RecyclerView.Adapter<OrganizationAdapter.OrgViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrgViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_org, parent, false)
        return OrgViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrgViewHolder, position: Int) {
        val org = organizations[position]
        holder.tvOrgName.text = "Org Name: ${org.organizationName}"
        holder.tvOrgId.text = "Org ID: ${org.organizationId}"

        holder.buttonLogin.setOnClickListener {
            onLoginClick(org)
        }
    }

    override fun getItemCount(): Int = organizations.size

    class OrgViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvOrgName: TextView = itemView.findViewById(R.id.tvOrgName)
        val tvOrgId: TextView = itemView.findViewById(R.id.tvOrgId)
        val buttonLogin: Button = itemView.findViewById(R.id.buttonOrgLogin)
    }
}
