# Exportar dados da IES em CSV dentro de um ZIP

Dados exportados precisam pertencer à IES do funcionário e refletir uma visão consistente durante a geração. A exportação é um ZIP transmitido diretamente, com consultas paginadas dentro de uma transação read-only `REPEATABLE_READ`; mantemos a transação durante a transmissão para evitar montar todo o arquivo em memória e preservar um único snapshot, aceitando que downloads lentos mantenham a transação aberta por mais tempo.
