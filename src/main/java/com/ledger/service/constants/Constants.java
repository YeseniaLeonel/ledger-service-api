package com.ledger.service.constants;

public class Constants {

    //Constantes de controller
    public static final String BASE_PATH = "/api/v1/transaction";
    public static final String TRANSACTION_PATH = "/save";

    //Constantes de Logs
    public static final String TRANSACTION_INITIATE = "Inicio de la transaccion";
    public static final String TRANSACTION_END = "Finaliza la transaccion";
    public static final String TRANSACTION_EXIST_VALIDATE = "Valida si existe transaccion";
    public static final String TRANSACTION_ALREADY_EXIST = "Transaccion ya ejecutada";
    public static final String ACCOUNT_EXIST_VALIDATE = "Valida si existe cuenta";
    public static final String TRANSACTION_PROCESSING= "Procesando transaccion";
    public static final String ACCOUNT_DOESNT_EXIST = "Account not found: ";
    public static final String EVENT_PUBLISHER_IN_PROCESS = "Publicando evento [{}] hacia RabbitMQ";
    public static final String EVENT_PUBLISHER_END = "Evento [{}] publicado exitosamente";
    public static final String RECONCILIATION_PROCESS_INITIATE = "Iniciando proceso de reconciliación nocturna por lotes...";
    public static final String RECONCILIATION_PROCESS_PAGE = "Página {} procesada con éxito";
    public static final String RECONCILIATION_PROCESS_END= "Reconciliación finalizada. Cuentas analizadas: {}. Discrepancias: {}";
    public static final String DRIFT_FOUND = "Drift detectado en cuenta {}: balance={}, ledgerBalance={}, diferencia={}";
    public static final String AUDITOR_PROCESS_PUBLISHER = "Evento {} publicado exitosamente";
    public static final String AUDITOR_FOUND_FILED_PROCESS =  "Evento {} marcado como FAILED tras {} intentos: {}";
    public static final String AUDITOR_ERROR_PROCESS =  "Error publicando evento {} (intento {}/{}): {}";

    //Constantes de Api
    public static final String CLEARING_ACCOUNT = "999910000222";
    public static final String APPROVED = "APPROVED";
    public static final String DECLINED = "DECLINED";
    public static final String EVENT_TYPE_DECLINE = "transaction.declined";
    public static final String EVENT_TYPE_AUTHORIZED = "transaction.authorized";
    public static final String TRANSACTION_EXCHANGE = "albo.transactions.exchange";
    public static final String TRANSACTION_QUEUE = "ledger.transaction.queue";
    public static final String ROUTING_KEY = "transaction.authorized";// o "ledger.exchange"

}
