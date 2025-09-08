package com.example.erpmobile.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.erpmobile.ui.theme.ErpMobileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Read saved user/org from SharedPreferences
        val sharedPref = getSharedPreferences("ERP_APP", MODE_PRIVATE)
        val username = sharedPref.getString("username", "Guest")
        val orgName = sharedPref.getString("org_name", "Unknown Org")

        setContent {
            ErpMobileTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = username ?: "Guest",
                        org = orgName ?: "Unknown Org",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, org: String, modifier: Modifier = Modifier) {
    Text(
        text = "Welcome $name from $org!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    ErpMobileTheme {
        Greeting("Isuru", "Isuru Hotel")
    }
}
