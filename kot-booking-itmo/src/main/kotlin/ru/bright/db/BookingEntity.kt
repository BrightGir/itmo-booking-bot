import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.Table
import ru.bright.db.UserStateEntity

object BookingEntity : Table("user_bookings") {

    val id = long("id").autoIncrement()
    override val primaryKey = PrimaryKey(id)

    val userId = long("user_id").references(UserStateEntity.userId, onDelete = ReferenceOption.CASCADE)
    val timeSlotId = long("time_slot_id")

}