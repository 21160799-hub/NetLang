// Extension de VS Code para NetLang: revisa el codigo mientras se escribe y subraya los errores en rojo.
// Funciona llamando al compilador (modo --diag), que analiza el texto del editor (aunque no este guardado).
'use strict';
const vscode = require('vscode');
const cp = require('child_process');
const path = require('path');

let coleccion;
let estado;
const temporizadores = new Map();
const procesos = new Map();
let avisoJava = false;

function config() { return vscode.workspace.getConfiguration('netlang'); }

function rutaClases(context) {
    const manual = String(config().get('classPath') || '').trim();
    return manual ? manual : path.join(context.extensionPath, 'classes');
}

/** Convierte la salida del compilador (una linea por error, separada por tabuladores) en diagnosticos de VS Code. */
function convertir(doc, salida) {
    const diags = [];
    for (const linea of String(salida).split(/\r?\n/)) {
        if (!linea.trim()) continue;
        const p = linea.split('\t');
        if (p.length < 6) continue;
        const ln = parseInt(p[0], 10), col = parseInt(p[1], 10), len = parseInt(p[2], 10);
        const codigo = p[3], fase = p[4], msg = p.slice(5).join(' ');
        const l = Math.min(Math.max((isNaN(ln) ? 1 : ln) - 1, 0), Math.max(doc.lineCount - 1, 0));
        const texto = doc.lineAt(l).text;
        let rango;
        if (!col || col < 1) {                       // error sin columna (por ejemplo, de la ejecucion simulada): toda la linea
            const ini = texto.length - texto.replace(/^\s+/, '').length;
            rango = new vscode.Range(l, ini, l, Math.max(texto.length, ini + 1));
        } else {
            let c = col - 1;
            if (c >= texto.length) c = Math.max(texto.length - 1, 0);   // al final de la linea: se marca el ultimo caracter
            let fin;
            if (len > 0) fin = Math.min(c + len, texto.length);
            else {
                const m = /^(?:[A-Za-z0-9_.]+|"[^"]*"?|\S)/.exec(texto.slice(c));
                fin = c + (m ? m[0].length : 1);
            }
            if (fin <= c) fin = Math.min(c + 1, texto.length);
            rango = new vscode.Range(l, c, l, fin);
        }
        const d = new vscode.Diagnostic(rango, msg, vscode.DiagnosticSeverity.Error);
        d.code = codigo;
        d.source = 'NetLang (' + fase + ')';
        diags.push(d);
    }
    return diags;
}

function actualizarEstado() {
    if (!estado) return;
    const ed = vscode.window.activeTextEditor;
    if (!ed || ed.document.languageId !== 'netlang') { estado.hide(); return; }
    const n = (coleccion.get(ed.document.uri) || []).length;
    estado.text = n === 0 ? '$(check) NetLang: sin errores' : '$(error) NetLang: ' + n + (n === 1 ? ' error' : ' errores');
    estado.tooltip = 'Clic para ver la lista de problemas';
    estado.show();
}

function avisarJava(detalle) {
    if (avisoJava) return;
    avisoJava = true;
    vscode.window.showWarningMessage('NetLang: no se pudo ejecutar Java (' + detalle + '). Instale el JDK 11 o superior y verifique que "java" este en el PATH, o indique la ruta en el ajuste netlang.javaPath.');
}

function analizar(doc, context) {
    const clave = doc.uri.toString();
    const version = doc.version;
    const previo = procesos.get(clave);
    if (previo) { previo.cancelado = true; try { previo.kill(); } catch (e) { /* ya termino */ } }

    const java = String(config().get('javaPath') || 'java').trim() || 'java';
    const args = ['-Dfile.encoding=UTF-8', '-XX:+UseSerialGC', '-XX:TieredStopAtLevel=1', '-Xshare:auto',
        '-cp', rutaClases(context), 'netlang.Main', '--diag'];
    let hijo;
    try { hijo = cp.spawn(java, args, { windowsHide: true }); }
    catch (e) { avisarJava(e.message); return; }

    let salida = '';
    let fallo = false;
    hijo.stdout.setEncoding('utf8');
    hijo.stdout.on('data', d => { salida += d; });
    hijo.stderr.on('data', () => { /* mensajes de Java (JAVA_TOOL_OPTIONS, etc.): se ignoran */ });
    hijo.stdin.on('error', () => { /* el proceso pudo cancelarse */ });
    hijo.on('error', e => { fallo = true; avisarJava(e.message); });
    const limite = setTimeout(() => { try { hijo.kill(); } catch (e) { /* nada */ } }, 15000);
    hijo.on('close', () => {
        clearTimeout(limite);
        if (procesos.get(clave) === hijo) procesos.delete(clave);
        if (hijo.cancelado || fallo) return;
        coleccion.set(doc.uri, convertir(doc, salida));
        actualizarEstado();
    });
    procesos.set(clave, hijo);
    hijo.stdin.end(doc.getText(), 'utf8');
}

function activate(context) {
    coleccion = vscode.languages.createDiagnosticCollection('netlang');
    context.subscriptions.push(coleccion);
    estado = vscode.window.createStatusBarItem(vscode.StatusBarAlignment.Left, 10);
    estado.command = 'workbench.actions.view.problems';
    context.subscriptions.push(estado);

    const programar = (doc, pronto) => {
        if (!doc || doc.languageId !== 'netlang') return;
        const clave = doc.uri.toString();
        clearTimeout(temporizadores.get(clave));
        const espera = pronto ? 0 : Math.max(100, Number(config().get('retardoMs')) || 400);
        temporizadores.set(clave, setTimeout(() => analizar(doc, context), espera));
    };

    context.subscriptions.push(
        vscode.workspace.onDidOpenTextDocument(doc => programar(doc, true)),
        vscode.workspace.onDidChangeTextDocument(e => programar(e.document, false)),
        vscode.workspace.onDidSaveTextDocument(doc => programar(doc, true)),
        vscode.workspace.onDidCloseTextDocument(doc => {
            const clave = doc.uri.toString();
            clearTimeout(temporizadores.get(clave));
            const p = procesos.get(clave); if (p) { p.cancelado = true; try { p.kill(); } catch (e) { /* nada */ } }
            coleccion.delete(doc.uri);
        }),
        vscode.window.onDidChangeActiveTextEditor(() => actualizarEstado()),
        vscode.workspace.onDidChangeConfiguration(e => {
            if (e.affectsConfiguration('netlang')) vscode.workspace.textDocuments.forEach(d => programar(d, true));
        })
    );

    // Correccion rapida: "¿Quiso decir 'while'?" -> reemplaza la palabra mal escrita
    context.subscriptions.push(vscode.languages.registerCodeActionsProvider('netlang', {
        provideCodeActions(doc, range, ctx) {
            const acciones = [];
            for (const d of ctx.diagnostics) {
                const m = /¿Quiso decir '([^']+)'\?/.exec(d.message);
                if (!m) continue;
                const accion = new vscode.CodeAction("Cambiar a '" + m[1] + "'", vscode.CodeActionKind.QuickFix);
                accion.diagnostics = [d];
                accion.isPreferred = true;
                accion.edit = new vscode.WorkspaceEdit();
                accion.edit.replace(doc.uri, d.range, m[1]);
                acciones.push(accion);
            }
            return acciones;
        }
    }, { providedCodeActionKinds: [vscode.CodeActionKind.QuickFix] }));

    vscode.workspace.textDocuments.forEach(d => programar(d, true));
    actualizarEstado();
}

function deactivate() {
    for (const p of procesos.values()) { try { p.kill(); } catch (e) { /* nada */ } }
    procesos.clear();
}

module.exports = { activate, deactivate, _convertir: convertir };
