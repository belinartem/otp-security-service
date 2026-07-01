package ru.promo.otp.service.notification;

import org.jsmpp.bean.Alphabet;
import org.jsmpp.bean.BindType;
import org.jsmpp.bean.ESMClass;
import org.jsmpp.bean.GeneralDataCoding;
import org.jsmpp.bean.NumberingPlanIndicator;
import org.jsmpp.bean.RegisteredDelivery;
import org.jsmpp.bean.SMSCDeliveryReceipt;
import org.jsmpp.bean.TypeOfNumber;
import org.jsmpp.session.BindParameter;
import org.jsmpp.session.SMPPSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;

@Service
public class SmsNotificationService implements NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(SmsNotificationService.class);

    private final String host;
    private final int port;
    private final String systemId;
    private final String password;
    private final String systemType;
    private final String sourceAddress;

    public SmsNotificationService(
            @Value("${app.smpp.host}") String host,
            @Value("${app.smpp.port}") int port,
            @Value("${app.smpp.system-id}") String systemId,
            @Value("${app.smpp.password}") String password,
            @Value("${app.smpp.system-type}") String systemType,
            @Value("${app.smpp.source-addr}") String sourceAddress
    ) {
        this.host = host;
        this.port = port;
        this.systemId = systemId;
        this.password = password;
        this.systemType = systemType;
        this.sourceAddress = sourceAddress;
    }

    @Override
    public void sendCode(String destination, String code, String operationId) {
        if (!StringUtils.hasText(destination)) {
            throw new IllegalArgumentException("Phone destination is required");
        }

        SMPPSession session = new SMPPSession();
        try {
            BindParameter bindParameter = new BindParameter(
                    BindType.BIND_TX,
                    systemId,
                    password,
                    systemType,
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    sourceAddress
            );

            session.connectAndBind(host, port, bindParameter);
            session.submitShortMessage(
                    systemType,
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    sourceAddress,
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    destination,
                    new ESMClass(),
                    (byte) 0,
                    (byte) 1,
                    null,
                    null,
                    new RegisteredDelivery(SMSCDeliveryReceipt.DEFAULT),
                    (byte) 0,
                    new GeneralDataCoding(Alphabet.ALPHA_DEFAULT),
                    (byte) 0,
                    ("Your code for operation " + operationId + ": " + code).getBytes(StandardCharsets.UTF_8)
            );
            logger.info("OTP code sent by SMPP to {}", destination);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send SMS by SMPP", e);
        } finally {
            try {
                session.unbindAndClose();
            } catch (Exception ignored) {
                // Эмулятор может разорвать соединение раньше. Для логики сервиса это не критично.
            }
        }
    }
}
