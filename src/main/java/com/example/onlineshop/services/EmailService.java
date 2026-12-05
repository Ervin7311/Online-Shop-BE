
package com.example.onlineshop.services;

import com.example.onlineshop.entitetes.Order;
import com.example.onlineshop.entitetes.OrderItem;
import com.example.onlineshop.entitetes.Product;
import com.example.onlineshop.entitetes.User;
import com.example.onlineshop.repositories.UserRepository;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import lombok.RequiredArgsConstructor;

import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    public void sendOrderConfirmation(Order order) throws MessagingException {

        Order savedOrder = entityManager.find(
                Order.class,
                order.getId()
        );

        if (savedOrder == null) {
            throw new RuntimeException("Order not found!");
        }

        User user = userRepository.findById(savedOrder.getUserId())
                .orElseThrow(() ->
                        new RuntimeException("User not found!")
                );

        String customerName = safe(user.getFullName());
        String customerEmail = user.getEmail();

        String orderId = String.valueOf(savedOrder.getId());

        String status = safe(savedOrder.getStatus());
        String address = safe(savedOrder.getShippingAddress());
        String paymentMethod = safe(savedOrder.getPaymentMethod());

        String orderDate = savedOrder.getOrderDate() != null
                ? savedOrder.getOrderDate().format(
                DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
        )
                : "-";

        StringBuilder productRows = new StringBuilder();

        BigDecimal calculatedTotal = BigDecimal.ZERO;

        if (savedOrder.getItems() == null ||
                savedOrder.getItems().isEmpty()) {

            throw new RuntimeException(
                    "Porosia nuk ka produkte të regjistruara!"
            );
        }

        for (OrderItem item : savedOrder.getItems()) {

            Product product = item.getProduct();

            String productName = product != null
                    ? safe(product.getName())
                    : "Produkt i panjohur";

            int quantity = item.getQuantity() != null
                    ? item.getQuantity()
                    : 0;

            BigDecimal unitPrice = item.getPriceAtOrder() != null
                    ? BigDecimal.valueOf(item.getPriceAtOrder())
                    : BigDecimal.ZERO;

            BigDecimal subtotal = unitPrice.multiply(
                    BigDecimal.valueOf(quantity)
            );

            calculatedTotal = calculatedTotal.add(subtotal);

            productRows.append("""
                    <tr>
                        <td style="padding:14px 10px;
                                   border-bottom:1px solid #eeeeee;
                                   color:#333333;">
                            <strong>%s</strong>
                        </td>

                        <td style="padding:14px 10px;
                                   border-bottom:1px solid #eeeeee;
                                   text-align:center;
                                   color:#555555;">
                            %d
                        </td>

                        <td style="padding:14px 10px;
                                   border-bottom:1px solid #eeeeee;
                                   text-align:right;
                                   color:#555555;">
                            € %s
                        </td>

                        <td style="padding:14px 10px;
                                   border-bottom:1px solid #eeeeee;
                                   text-align:right;
                                   font-weight:bold;
                                   color:#172554;">
                            € %s
                        </td>
                    </tr>
                    """.formatted(
                    productName,
                    quantity,
                    money(unitPrice),
                    money(subtotal)
            ));
        }

        // Totali nga databaza
        BigDecimal totalAmount = savedOrder.getTotalAmount() != null
                ? savedOrder.getTotalAmount()
                : calculatedTotal;

        // Krijojme HTML email
        String html = """
                <!DOCTYPE html>
                <html lang="sq">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">
                    <title>Konfirmimi i porosisë</title>
                </head>

                <body style="margin:0;
                             padding:0;
                             background-color:#f1f5f9;
                             font-family:Arial,Helvetica,sans-serif;
                             color:#333333;">

                    <table width="100%"
                           cellpadding="0"
                           cellspacing="0"
                           border="0"
                           style="background:#f1f5f9;padding:25px 10px;">

                        <tr>
                            <td align="center">

                                <table width="100%"
                                       cellpadding="0"
                                       cellspacing="0"
                                       border="0"
                                       style="max-width:650px;
                                              background:#ffffff;
                                              border-radius:12px;
                                              overflow:hidden;">

                                    <!-- HEADER -->
                                    <tr>
                                        <td style="background:#172554;
                                                   padding:30px 20px;
                                                   text-align:center;">

                                            <h1 style="margin:0;
                                                       color:#ffffff;
                                                       font-size:27px;
                                                       letter-spacing:2px;">
                                                ONLINE SHOP
                                            </h1>

                                            <p style="margin:10px 0 0;
                                                      color:#cbd5e1;
                                                      font-size:14px;">
                                                Faleminderit që zgjodhët dyqanin tonë!
                                            </p>

                                        </td>
                                    </tr>

                                    <!-- CONTENT -->
                                    <tr>
                                        <td style="padding:30px 24px;">

                                            <div style="text-align:center;
                                                        margin-bottom:25px;">

                                                <div style="width:60px;
                                                            height:60px;
                                                            line-height:60px;
                                                            margin:auto;
                                                            border-radius:50%;
                                                            background:#dcfce7;
                                                            color:#15803d;
                                                            font-size:32px;">
                                                    &#10003;
                                                </div>

                                                <h2 style="color:#15803d;
                                                           margin:18px 0 8px;
                                                           font-size:23px;">
                                                    Porosia u pranua me sukses!
                                                </h2>

                                                <p style="color:#64748b;
                                                          font-size:14px;
                                                          line-height:1.6;">
                                                    Përshëndetje
                                                    <strong>{{CUSTOMER_NAME}}</strong>,
                                                    porosia juaj është regjistruar
                                                    me sukses.
                                                </p>

                                            </div>

                                            <!-- ORDER INFO -->
                                            <div style="background:#f8fafc;
                                                        border:1px solid #e2e8f0;
                                                        border-radius:8px;
                                                        padding:18px;
                                                        margin-bottom:25px;">

                                                <h3 style="margin:0 0 15px;
                                                           color:#172554;">
                                                    Detajet e porosisë
                                                </h3>

                                                <table width="100%"
                                                       cellpadding="6"
                                                       cellspacing="0">

                                                    <tr>
                                                        <td style="color:#64748b;">
                                                            Numri i porosisë
                                                        </td>
                                                        <td align="right">
                                                            <strong>#{{ORDER_ID}}</strong>
                                                        </td>
                                                    </tr>

                                                    <tr>
                                                        <td style="color:#64748b;">
                                                            Data
                                                        </td>
                                                        <td align="right">
                                                            <strong>{{ORDER_DATE}}</strong>
                                                        </td>
                                                    </tr>

                                                    <tr>
                                                        <td style="color:#64748b;">
                                                            Statusi
                                                        </td>
                                                        <td align="right">
                                                            <span style="background:#dcfce7;
                                                                         color:#15803d;
                                                                         padding:5px 10px;
                                                                         border-radius:20px;
                                                                         font-weight:bold;">
                                                                {{STATUS}}
                                                            </span>
                                                        </td>
                                                    </tr>

                                                </table>
                                            </div>

                                            <!-- PRODUCTS -->
                                            <h3 style="color:#172554;
                                                       margin-bottom:15px;">
                                                Produktet e porositura
                                            </h3>

                                            <table width="100%"
                                                   cellpadding="0"
                                                   cellspacing="0"
                                                   border="0"
                                                   style="border-collapse:collapse;
                                                          font-size:13px;">

                                                <thead>
                                                    <tr style="background:#172554;
                                                               color:#ffffff;">

                                                        <th align="left"
                                                            style="padding:12px 10px;">
                                                            Produkti
                                                        </th>

                                                        <th align="center"
                                                            style="padding:12px 5px;">
                                                            Sasia
                                                        </th>

                                                        <th align="right"
                                                            style="padding:12px 5px;">
                                                            Çmimi
                                                        </th>

                                                        <th align="right"
                                                            style="padding:12px 10px;">
                                                            Subtotali
                                                        </th>

                                                    </tr>
                                                </thead>

                                                <tbody>
                                                    {{PRODUCT_ROWS}}
                                                </tbody>

                                            </table>

                                            <!-- TOTAL -->
                                            <div style="background:#f8fafc;
                                                        border-radius:8px;
                                                        padding:20px;
                                                        margin-top:20px;
                                                        text-align:right;">

                                                <p style="margin:0;
                                                          color:#64748b;
                                                          font-size:14px;">
                                                    Totali i porosisë
                                                </p>

                                                <h2 style="margin:8px 0 0;
                                                           color:#15803d;
                                                           font-size:27px;">
                                                    € {{TOTAL}}
                                                </h2>

                                            </div>

                                            <!-- DELIVERY DETAILS -->
                                            <h3 style="color:#172554;
                                                       margin-top:28px;">
                                                Informacionet e dërgesës
                                            </h3>

                                            <div style="border:1px solid #e2e8f0;
                                                        border-radius:8px;
                                                        padding:18px;">

                                                <p style="margin:0 0 12px;
                                                          font-size:14px;">
                                                    <strong>Adresa e dërgesës:</strong>
                                                    <br>
                                                    {{ADDRESS}}
                                                </p>

                                                <p style="margin:0;
                                                          font-size:14px;">
                                                    <strong>Mënyra e pagesës:</strong>
                                                    <br>
                                                    {{PAYMENT_METHOD}}
                                                </p>

                                            </div>

                                            <!-- FOOTER MESSAGE -->
                                            <p style="margin-top:25px;
                                                      color:#64748b;
                                                      font-size:14px;
                                                      line-height:1.7;">
                                                Do t'ju njoftojmë për çdo
                                                përditësim të porosisë suaj.
                                                Faleminderit për besimin tuaj!
                                            </p>

                                            <p style="color:#172554;
                                                      font-weight:bold;">
                                                Ekipi Online Shop
                                            </p>

                                        </td>
                                    </tr>

                                    <!-- FOOTER -->
                                    <tr>
                                        <td style="background:#f8fafc;
                                                   padding:20px;
                                                   text-align:center;
                                                   border-top:1px solid #e2e8f0;">

                                            <p style="margin:0 0 7px;
                                                      color:#64748b;
                                                      font-size:12px;">
                                                ONLINE SHOP
                                            </p>

                                            <p style="margin:0;
                                                      color:#94a3b8;
                                                      font-size:11px;">
                                                Ky është një email automatik.
                                                Ju lutemi mos iu përgjigjni këtij email-i.
                                            </p>

                                        </td>
                                    </tr>

                                </table>

                            </td>
                        </tr>
                    </table>

                </body>
                </html>
                """;

        // Vendosim vlerat në HTML
        html = html
                .replace("{{CUSTOMER_NAME}}", customerName)
                .replace("{{ORDER_ID}}", safe(orderId))
                .replace("{{ORDER_DATE}}", safe(orderDate))
                .replace("{{STATUS}}", status)
                .replace("{{PRODUCT_ROWS}}", productRows.toString())
                .replace("{{TOTAL}}", money(totalAmount))
                .replace("{{ADDRESS}}", address)
                .replace("{{PAYMENT_METHOD}}", paymentMethod);

        // Dergojme emailin
        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper = new MimeMessageHelper(
                message,
                true,
                "UTF-8"
        );

        helper.setFrom("ervinsegaqa@gmail.com");
        helper.setTo(customerEmail);

        helper.setSubject(
                "Porosia #" + orderId + " u konfirmua - Online Shop"
        );

        helper.setText(html, true);

        mailSender.send(message);
    }

    private String money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String safe(String value) {

        if (value == null || value.isBlank()) {
            return "-";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
