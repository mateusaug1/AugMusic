#!/usr/bin/env bash
# ============================================================
#  WMusic — Painel de Administração (admin.sh)
#
#  Uso:
#    bash admin.sh              # gera config.json + valida + avisa
#    bash admin.sh --commit     # gera + valida + commit + push
#    bash admin.sh --check      # só valida (não gera)
#    bash admin.sh --dry-run    # mostra o que faria, sem escrever
#
#  Este arquivo é PRIVADO (está no .gitignore).
#  O config.json gerado É versionado.
# ============================================================

set -euo pipefail

# ---------- FLAGS ----------
DO_COMMIT=false
DO_CHECK=false
DO_DRY=false

for arg in "$@"; do
  case "$arg" in
    --commit)  DO_COMMIT=true ;;
    --check)   DO_CHECK=true ;;
    --dry-run) DO_DRY=true ;;
    -h|--help)
      echo "Uso: bash admin.sh [--commit] [--check] [--dry-run]"
      exit 0
      ;;
    *)
      echo "❌ Flag desconhecida: $arg"
      echo "Uso: bash admin.sh [--commit] [--check] [--dry-run]"
      exit 1
      ;;
  esac
done

# ---------- CONFIGURAÇÕES DO SITE ----------
SITE_VERSAO="V25.0.0"
SITE_BUILD="25.0.0"
APK_NOME="WMusic-25.0.0-release.apk"
APK_URL="https://github.com/mateusaug1/AugMusic/releases/download/v25.0.0/app-release.apk"
REPO_URL="https://github.com/mateusaug1/AugMusic"
RELEASES_URL="https://github.com/mateusaug1/AugMusic/releases"

# ---------- POPUP DE ATUALIZAÇÃO ----------
POPUP_ATIVO=true
POPUP_TITULO="Atualização em andamento"
POPUP_MENSAGEM="O WMusic está sendo atualizado para a ${SITE_VERSAO}. O download do APK estará disponível em instantes. Enquanto isso, acompanhe o progresso pelo repositório oficial no GitHub."
POPUP_BTN_PRIMARIO_TEXTO="Ver no GitHub"
POPUP_BTN_PRIMARIO_URL="${RELEASES_URL}"
POPUP_BTN_SECUNDARIO_TEXTO="Fechar"

# ---------- CORES ----------
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
BLUE='\033[0;34m'
NC='\033[0m'

info()  { echo -e "${BLUE}ℹ${NC}  $*"; }
ok()    { echo -e "${GREEN}✅${NC} $*"; }
warn()  { echo -e "${YELLOW}⚠️${NC}  $*"; }
err()   { echo -e "${RED}❌${NC} $*"; }

# ---------- GERAÇÃO DO JSON ----------
generate_json() {
  cat <<EOF
{
  "site": {
    "versao": "${SITE_VERSAO}",
    "build": "${SITE_BUILD}",
    "apkNome": "${APK_NOME}",
    "apkUrl": "${APK_URL}",
    "repoUrl": "${REPO_URL}",
    "releasesUrl": "${RELEASES_URL}"
  },
  "popup": {
    "ativo": ${POPUP_ATIVO},
    "titulo": "${POPUP_TITULO}",
    "mensagem": "${POPUP_MENSAGEM}",
    "botaoPrimario": {
      "texto": "${POPUP_BTN_PRIMARIO_TEXTO}",
      "url": "${POPUP_BTN_PRIMARIO_URL}"
    },
    "botaoSecundario": {
      "texto": "${POPUP_BTN_SECUNDARIO_TEXTO}"
    }
  }
}
EOF
}

# ---------- MODO --check (só valida) ----------
if $DO_CHECK; then
  info "Modo --check: validando config.json atual..."
  if [[ ! -f config.json ]]; then
    err "config.json não existe. Rode: bash admin.sh"
    exit 1
  fi

  # Valida JSON com python3 (se disponível) ou jq
  if command -v python3 >/dev/null 2>&1; then
    if python3 -c "import json,sys; json.load(open('config.json'))" 2>/dev/null; then
      ok "config.json é um JSON válido."
    else
      err "config.json está com JSON inválido!"
      exit 1
    fi
  elif command -v jq >/dev/null 2>&1; then
    if jq empty config.json 2>/dev/null; then
      ok "config.json é um JSON válido."
    else
      err "config.json está com JSON inválido!"
      exit 1
    fi
  else
    warn "python3/jq não encontrados — pulando validação de sintaxe."
  fi

  # Mostra versão atual do config.json
  if command -v python3 >/dev/null 2>&1; then
    VERSAO_ATUAL=$(python3 -c "import json; print(json.load(open('config.json'))['site']['versao'])" 2>/dev/null || echo "?")
    info "Versão no config.json: ${VERSAO_ATUAL}"
  fi

  # Compara com o que está no Git
  if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    if git diff --quiet config.json 2>/dev/null; then
      ok "config.json está igual ao commitado no Git."
    else
      warn "config.json tem mudanças NÃO commitadas."
      git --no-pager diff --stat config.json || true
    fi
  fi
  exit 0
fi

# ---------- MODO --dry-run ----------
if $DO_DRY; then
  info "Modo --dry-run: mostrando o que seria gerado (nada será escrito):"
  echo "----------------------------------------"
  generate_json
  echo "----------------------------------------"
  info "Versão: ${SITE_VERSAO}"
  info "Popup ativo: ${POPUP_ATIVO}"
  exit 0
fi

# ---------- GERAÇÃO NORMAL ----------
info "Gerando config.json..."
generate_json > config.json
ok "config.json gerado com sucesso."
echo "   Versão:      ${SITE_VERSAO}"
echo "   Build:       ${SITE_BUILD}"
echo "   APK:         ${APK_NOME}"
echo "   Popup ativo: ${POPUP_ATIVO}"

# ---------- VALIDAÇÃO DE SINTAXE ----------
if command -v python3 >/dev/null 2>&1; then
  if python3 -c "import json; json.load(open('config.json'))" 2>/dev/null; then
    ok "JSON válido."
  else
    err "JSON inválido! Verifique aspas/escapes no admin.sh."
    exit 1
  fi
elif command -v jq >/dev/null 2>&1; then
  if jq empty config.json 2>/dev/null; then
    ok "JSON válido."
  else
    err "JSON inválido! Verifique aspas/escapes no admin.sh."
    exit 1
  fi
else
  warn "python3/jq não encontrados — não foi possível validar o JSON."
fi

# ---------- COMPARA COM GIT ----------
if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  if git diff --quiet config.json 2>/dev/null && \
     git ls-files --error-unmatch config.json >/dev/null 2>&1; then
    ok "config.json está igual ao commitado no Git."
    CHANGED=false
  else
    warn "config.json tem mudanças NÃO commitadas."
    git --no-pager diff --stat config.json || true
    CHANGED=true
  fi
else
  warn "Não está dentro de um repositório Git — pulando comparação."
  CHANGED=false
fi

# ---------- COMMIT AUTOMÁTICO (--commit) ----------
if $DO_COMMIT; then
  if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    err "Não está dentro de um repositório Git. Abortando --commit."
    exit 1
  fi

  if $CHANGED; then
    info "Fazendo commit de config.json..."
    git add config.json
    git commit -m "chore: atualiza config para ${SITE_VERSAO}"
    ok "Commit criado."

    info "Fazendo push..."
    if git push; then
      ok "Push concluído."
    else
      err "Push falhou. Verifique remoto/branch."
      exit 1
    fi
  else
    info "Nada para commitar (config.json já está atualizado no Git)."
  fi
fi

# ---------- RESUMO FINAL ----------
echo ""
if $CHANGED; then
  if ! $DO_COMMIT; then
    info "Próximos passos:"
    echo "   git add config.json"
    echo "   git commit -m \"chore: atualiza config para ${SITE_VERSAO}\""
    echo "   git push"
    echo ""
    info "Ou rode: bash admin.sh --commit"
  fi
else
  ok "Tudo sincronizado."
fi
