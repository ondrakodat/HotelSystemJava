-- Testovací pokoje pro rezervace v lokální PostgreSQL.
-- Cena je za noc v Kč. Spusť po prvním startu backendu, který vytvoří tabulku a sekvenci.

WITH test_rooms (room_number, floor, type, capacity, price) AS (
    VALUES
        (101, 1, 'SINGLE_BED', 1, 2490),
        (102, 1, 'SINGLE_BED', 1, 2490),
        (201, 2, 'DOUBLE_BED', 2, 3190),
        (202, 2, 'DOUBLE_BED', 2, 3190),
        (301, 3, 'FAMILY',     4, 4190),
        (302, 3, 'FAMILY',     4, 4190),
        (401, 4, 'APARTMA',    4, 5690),
        (402, 4, 'APARTMA',    6, 6490)
), inserted_rooms AS (
    INSERT INTO public.room (id, room_number, floor, type, capacity, state, price)
    SELECT nextval('public.room_seq'), room_number, floor, type, capacity, 'AVAILABLE', price
    FROM test_rooms AS test_room
    WHERE NOT EXISTS (
        SELECT 1 FROM public.room AS existing_room
        WHERE existing_room.room_number = test_room.room_number
    )
    ON CONFLICT (room_number) DO NOTHING
    RETURNING room_number, floor, type, capacity, state, price
)
SELECT * FROM inserted_rooms ORDER BY room_number;
