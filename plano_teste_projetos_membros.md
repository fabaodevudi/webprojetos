# Plano de Teste Manual: Cadastro de Projetos e Vinculação de Membros

Este documento descreve os cenários de teste manuais focados na interface web (JSF/jCompany) para o módulo de Projetos, com ênfase especial no componente de Mestre-Detalhe e nas janelas modais (Popups) de seleção de membros.

## 1. Acesso e Navegação Básica
**Objetivo:** Garantir que a tela seja carregada corretamente e sem falhas de layout.
- [ ] Acessar a aplicação webprojetos com um usuário válido (ex: admin).
- [ ] Navegar até o menu de **Cadastro de Projetos**.
- [ ] Verificar se a página carrega sem lançar exceções (ex: `Target Unreachable`) na tela ou no console do servidor.
- [ ] Avaliar se o layout e o grid de componentes respeita as margens corretas, sem elementos sobrepostos ou cortados.

## 2. Formulário Mestre (Dados do Projeto)
**Objetivo:** Validar o comportamento dos campos principais do projeto.
- [ ] Inserir os campos obrigatórios básicos (Nome, Data Inicial, Status).
- [ ] Verificar o campo **Orçamento Total**: garantir que ele obedeça a largura estipulada e não quebre a linha incorretamente no layout moderno.
- [ ] Verificar o campo **Risco**: deve estar renderizado como *Read-only* (desabilitado para digitação) e com cor de fundo distinta (ex: cinza claro `f8fafc`).
- [ ] Testar a lupa de vinculação direta de **Gerente** (se aplicável ao mestre):
  - [ ] Ao clicar, o popup deve ser exibido.
  - [ ] A seleção deve trazer o nome do gerente selecionado para o input na tela mãe.

## 3. Seleção Modal de Membros (`membrosSel`)
**Objetivo:** Testar o visual e a funcionalidade do popup, foco das últimas correções de CSS e integrações do framework.
- [ ] Na grade de Detalhes (Membros do Projeto), adicionar uma nova linha.
- [ ] Clicar no botão da Lupa (seleção de vinculado) para buscar um Membro.
- [ ] **Validação Visual no Popup:**
  - [ ] A tabela de resultados ("Resultado") deve ocupar 100% da largura da janela, exibindo Nome, E-mail e Atribuição.
  - [ ] Não deve existir nenhum "fundo preto" cobrindo a tabela ou as palavras (a classe `threedlightshadow` do `linhapar` e `linhaimpar` foi anulada e deve exibir fundo branco).
  - [ ] O texto e os links devem estar visíveis, em tons de cinza escuro/azul, sem formatação legada vermelha.
- [ ] **Validação Funcional:**
  - [ ] Passar o mouse sobre uma linha: a linha inteira deve exibir um efeito de destaque (`hover` azul claro/cinza claro).
  - [ ] Clicar sobre um Membro listado (ex: "Ana Silva").
  - [ ] O popup deve fechar imediatamente (sem refresh da tela inteira).
  - [ ] Os campos de ID (hidden) e Nome devem ser preenchidos corretamente na linha do detalhe.

## 4. Tabela de Detalhes (CRUD de Membros)
**Objetivo:** Garantir a persistência e a lógica de edição da tabela tabular de membros.
- [ ] Adicionar Múltiplos Membros: Inserir pelo menos 3 membros distintos na tabela de detalhes usando o popup.
- [ ] **Campo Atribuição:** Selecionar diferentes papéis para cada membro na combo box (ex: Desenvolvedor, Analista, Tech Lead).
- [ ] **Gravar:** Clicar no botão `F12-Gravar` da barra de ações.
- [ ] Aguardar a mensagem de sucesso do framework (Mensagem: Gravação efetuada com sucesso).
- [ ] **Edição:** Alterar a atribuição de um dos membros já salvos e adicionar mais um novo membro. Gravar novamente.
- [ ] **Exclusão (Lógica/Física):** Marcar a caixa de seleção de exclusão (lixeira) ao lado de um membro salvo.
  - [ ] Gravar a alteração.
  - [ ] Verificar se a linha excluída sumiu da tela.

## 5. Pesquisa e Retorno de Dados
**Objetivo:** Garantir que os dados do Mestre e os seus Detalhes sejam hidratados corretamente vindos do banco de dados.
- [ ] Clicar no botão `Limpar`.
- [ ] Clicar no botão `F9-Pesquisar`.
- [ ] Selecionar o Projeto gravado no passo anterior.
- [ ] Verificar se todos os campos do Mestre vieram com os valores corretos.
- [ ] Validar a grade de Detalhes: os Membros do Projeto devem ser carregados exatamente como foram deixados no último Gravar, com as Atribuições corretas em cada combobox.

## 6. Validações e Tratamento de Erro
**Objetivo:** Testar se as validações de interface barram fluxos incorretos.
- [ ] Adicionar uma nova linha de membro e preencher a Atribuição, mas deixar o Membro vazio (sem usar a Lupa). Tentar Gravar.
- [ ] O sistema deve barrar a gravação indicando que o campo membro é obrigatório.
- [ ] Tentar gravar o projeto com o campo Nome (mestre) em branco. O sistema deve emitir erro de validação (Required/Obrigatório).

---
**Nota sobre Manutenção:** Se a tela `membrosSel` voltar a apresentar fundo preto, certifique-se de que o bloco `<style>` contendo as regras de `.linhapar` e `.webprojetos-selection-table` não foi acidentalmente removido do arquivo `membrosSel.xhtml` e que a estrutura de `<table HTML>` foi mantida em vez do nativo `<plcf:tabela>`.
