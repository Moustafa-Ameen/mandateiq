-- The V2 seed hash did not match the documented demo password ("password").
-- Only replace it if it is still the original seed value, so a changed password is left alone.
update advisors
set password_hash = '$2a$10$jZYUnwqDpIREhC3mkgwUYuKhlPACK9loqk2HUBGQZ7A48t6WAHJ7i'
where email = 'advisor@example.com'
  and password_hash = '$2a$10$7EqJtq98hPqEX7fNZaFWoOhiKkzjAnWRa7lYlryL69N6xX.7iWObK';
