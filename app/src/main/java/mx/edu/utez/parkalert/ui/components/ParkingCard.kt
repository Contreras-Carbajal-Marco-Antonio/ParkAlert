package mx.edu.utez.parkalert.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.ui.theme.Blue100
import mx.edu.utez.parkalert.ui.theme.Blue700
import mx.edu.utez.parkalert.ui.theme.Emerald100
import mx.edu.utez.parkalert.ui.theme.Emerald800
import mx.edu.utez.parkalert.ui.theme.Slate100
import mx.edu.utez.parkalert.ui.theme.Slate200
import mx.edu.utez.parkalert.ui.theme.Slate400
import mx.edu.utez.parkalert.ui.theme.Slate500

/** Etiqueta de tarifa: verde para calle gratis, azul para cocheras. */
@Composable
fun BillingTag(parking: Parking) {
    Tag(
        text = formatBilling(parking.billingType, parking.price),
        background = if (parking.isStreet) Emerald100 else Blue100,
        contentColor = if (parking.isStreet) Emerald800 else Blue700
    )
}

/** Tarjeta de un estacionamiento en el modo "Lista" del cliente. */
@Composable
fun ParkingCard(
    parking: Parking,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Slate200)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BillingTag(parking)
                Spacer(Modifier.height(4.dp))
                Text(parking.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    parking.reference,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 8.dp)) {
                Text(
                    "${parking.availableSpots}/${parking.totalSpots} libres",
                    modifier = Modifier
                        .background(Slate100, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text("A ${formatDistance(parking.distanceMeters)}", fontSize = 11.sp, color = Slate400)
            }
        }
    }
}
