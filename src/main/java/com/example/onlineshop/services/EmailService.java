
package com.example.onlineshop.services;

import com.example.onlineshop.entitetes.Order;
import com.example.onlineshop.entitetes.User;
import com.example.onlineshop.repositories.UserRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final UserRepository userRepository;

    public void sendOrderConfirmation(Order order)
            throws MessagingException {

        // Marrja e klientit nga tabela users përmes userId
        User user = userRepository.findById(order.getUserId())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        String customerName = user.getFullName();
        String customerEmail = user.getEmail();

        // Marrja e të dhënave nga porosia
        String orderId = String.valueOf(order.getId());
        String status = order.getStatus();
        String address = order.getShippingAddress();
        String paymentMethod = order.getPaymentMethod();

        String total = order.getTotalAmount()
                .setScale(2, java.math.RoundingMode.HALF_UP)
                .toPlainString();

        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper =
                new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom("ervinsegaqa@gmail.com");
        helper.setTo(customerEmail);

        helper.setSubject(
                "Porosia #" + orderId + " u pranua me sukses!"
        );

        String html = """
            <!DOCTYPE html>
            <html>
            <body style="margin:0;background:#f4f6f8;
                         font-family:Arial,sans-serif;color:#333;">

              <div style="max-width:600px;margin:30px auto;
                          background:#ffffff;border-radius:10px;
                          overflow:hidden;">

                <div style="background:#172554;color:white;
                            padding:28px;text-align:center;">
                  <h1>ONLINE SHOP</h1>
                  <p>Faleminderit që zgjodhët dyqanin tonë!</p>
                </div>

                <div style="padding:30px;">

                  <h2 style="color:#15803d;text-align:center;">
                    Porosia u pranua me sukses!
                  </h2>

                  <p>Përshëndetje %s,</p>

                  <p>
                    Porosia juaj është regjistruar me sukses.
                    Më poshtë mund t'i gjeni detajet e saj.
                  </p>

                  <hr style="border:0;border-top:1px solid #eee;">

                  <h3>Detajet e porosisë</h3>

                  <p>Numri i porosisë: <b>#%s</b></p>
                  <p>Statusi: <b>%s</b></p>
                  <p>Adresa: %s</p>
                  <p>Metoda e pagesës: %s</p>

                  <hr style="border:0;border-top:1px solid #eee;">

                  <h3>Totali i porosisë</h3>

                  <h2 style="color:#15803d;">
                    € %s
                  </h2>

                  <p>
                    Do t'ju njoftojmë për përditësimet
                    e porosisë suaj.
                  </p>
                  
                  <a href="http://localhost:4200/order">
                        Shiko përmbajtjet
                  </a>

                  <p>Faleminderit për besimin tuaj!</p>

                  <b>Ekipi Online Shop</b>

                </div>

                <div style="background:#f4f6f8;padding:20px;
                            text-align:center;font-size:12px;color:#777;">
                  Ky është një email automatik.
                  Ju lutemi mos iu përgjigjni këtij email-i.
                </div>

              </div>

            </body>
            </html>
            """.formatted(
                customerName,
                orderId,
                status,
                address,
                paymentMethod,
                total
        );

        helper.setText(html, true);

        mailSender.send(message);
    }
}
