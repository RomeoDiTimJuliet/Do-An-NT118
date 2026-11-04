import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import { execFile } from "node:child_process";
import fs from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { promisify } from "node:util";
import { parse } from "@babel/parser";
import { Resvg } from "@resvg/resvg-js";

const runFile = promisify(execFile);
const projectRoot = fileURLToPath(new URL("../", import.meta.url));
const rawRoot = path.join(projectRoot, "design/assets");
const drawableRoot = path.join(projectRoot, "app/src/main/res/drawable-nodpi");
const mapPath = path.join(projectRoot, "design/assets-map.json");
const scale = 3;

function hash(bytes) {
  return createHash("sha256").update(bytes).digest("hex");
}

function ordered(value) {
  if (Array.isArray(value)) return value.map(ordered);
  if (!value || typeof value !== "object") return value;
  return Object.fromEntries(Object.keys(value).sort().map(key => [key, ordered(value[key])]));
}

async function writeChanged(file, bytes) {
  const previous = await fs.readFile(file).catch(error => {
    if (error.code !== "ENOENT") throw error;
    return null;
  });
  const buffer = Buffer.isBuffer(bytes) ? bytes : Buffer.from(bytes);
  if (!previous || !previous.equals(buffer)) await fs.writeFile(file, buffer);
}

export function validateAssetUrl(value) {
  const url = new URL(value);
  assert.equal(url.protocol, "https:", `Unsupported asset protocol: ${value}`);
  assert.equal(url.hostname, "www.figma.com", `Unsupported asset host: ${value}`);
  assert.equal(url.username + url.password + url.port + url.search + url.hash, "");
  assert.match(value, /^https:\/\/www\.figma\.com\/api\/mcp\/asset\/[A-Za-z0-9-]+\/[A-Za-z0-9_.-]+\.(svg|png)$/i);
  assert(!value.includes("/../") && !value.includes("/./"));
  return { extension: path.posix.extname(url.pathname).slice(1).toLowerCase() };
}

function evaluate(node, scope) {
  if (!node) return undefined;
  if (["StringLiteral", "NumericLiteral", "BooleanLiteral"].includes(node.type)) return node.value;
  if (node.type === "NullLiteral") return null;
  if (node.type === "Identifier") {
    if (node.name === "undefined") return undefined;
    assert(Object.hasOwn(scope, node.name), `Unresolved identifier: ${node.name}`);
    return scope[node.name];
  }
  if (["TSAsExpression", "TSNonNullExpression", "ParenthesizedExpression"].includes(node.type)) return evaluate(node.expression, scope);
  if (node.type === "TemplateLiteral") {
    return node.quasis.map((part, index) => part.value.cooked + (index < node.expressions.length ? String(evaluate(node.expressions[index], scope)) : "")).join("");
  }
  if (node.type === "ArrayExpression") return node.elements.map(element => evaluate(element, scope));
  if (node.type === "ConditionalExpression") return evaluate(node.test, scope) ? evaluate(node.consequent, scope) : evaluate(node.alternate, scope);
  if (node.type === "UnaryExpression" && node.operator === "!") return !evaluate(node.argument, scope);
  if (node.type === "UnaryExpression" && node.operator === "-") return -evaluate(node.argument, scope);
  if (node.type === "LogicalExpression") {
    const left = evaluate(node.left, scope);
    if (node.operator === "&&") return left && evaluate(node.right, scope);
    if (node.operator === "||") return left || evaluate(node.right, scope);
    if (node.operator === "??") return left ?? evaluate(node.right, scope);
  }
  if (node.type === "BinaryExpression") {
    const left = evaluate(node.left, scope);
    const right = evaluate(node.right, scope);
    if (node.operator === "===") return left === right;
    if (node.operator === "!==") return left !== right;
    if (node.operator === "+") return left + right;
  }
  if (node.type === "CallExpression" && node.callee.type === "MemberExpression" && node.callee.property.name === "includes") {
    const receiver = evaluate(node.callee.object, scope);
    assert(Array.isArray(receiver) || typeof receiver === "string");
    return receiver.includes(evaluate(node.arguments[0], scope));
  }
  throw new Error(`Unsupported static expression: ${node.type}`);
}

function attributes(opening, scope) {
  const result = {};
  for (const attribute of opening.attributes) {
    assert.equal(attribute.type, "JSXAttribute", "Spread attributes are unsupported");
    const name = attribute.name.name;
    if (!["src", "id", "data-node-id", "className", "checked", "state", "selected", "marked"].includes(name)) continue;
    result[name] = !attribute.value ? true : attribute.value.type === "JSXExpressionContainer"
      ? evaluate(attribute.value.expression, scope) : attribute.value.value;
  }
  return result;
}

function bindFunction(declaration, globals, props) {
  const scope = { ...globals };
  const parameter = declaration.params[0];
  if (parameter?.type === "ObjectPattern") {
    for (const property of parameter.properties) {
      assert.equal(property.type, "ObjectProperty");
      const key = property.key.name;
      const target = property.value;
      if (target.type === "AssignmentPattern") scope[target.left.name] = props[key] ?? evaluate(target.right, scope);
      else scope[target.name] = props[key];
    }
  }
  return scope;
}

function returnExpression(statements, scope) {
  for (const statement of statements) {
    if (statement.type === "VariableDeclaration") {
      for (const declaration of statement.declarations) {
        assert.equal(declaration.id.type, "Identifier");
        scope[declaration.id.name] = evaluate(declaration.init, scope);
      }
    } else if (statement.type === "ReturnStatement") return { expression: statement.argument, scope };
    else if (statement.type === "IfStatement") {
      const branch = evaluate(statement.test, scope) ? statement.consequent : statement.alternate;
      if (branch) {
        const returned = returnExpression(branch.type === "BlockStatement" ? branch.body : [branch], scope);
        if (returned) return returned;
      }
    } else if (statement.type !== "EmptyStatement") throw new Error(`Unsupported function statement: ${statement.type}`);
  }
  return null;
}

function walkGeometry(root, index = new Map()) {
  index.set(root.id, root);
  for (const child of root.ch || []) walkGeometry(child, index);
  return index;
}

function normalizeNodeId(value) {
  return typeof value === "string" && value.startsWith("node-") ? value.slice(5).replaceAll("_", ":") : value;
}

function classDimensions(className = "") {
  const size = className.match(/(?:^|\s)size-\[([\d.]+)px\]/)?.[1];
  const width = size ?? className.match(/(?:^|\s)w-\[([\d.]+)px\]/)?.[1];
  const height = size ?? className.match(/(?:^|\s)h-\[([\d.]+)px\]/)?.[1];
  return { width: width === undefined ? undefined : Number(width), height: height === undefined ? undefined : Number(height) };
}

function variantProps(declaration, aliases, globals) {
  const parameter = declaration.params[0];
  if (parameter?.type !== "ObjectPattern") return [{}];
  const typeName = parameter.typeAnnotation?.typeAnnotation?.typeName?.name;
  const members = aliases.get(typeName)?.typeAnnotation?.members || [];
  let combinations = [{}];
  for (const property of parameter.properties) {
    const key = property.key.name;
    if (key === "className") continue;
    const member = members.find(item => item.key?.name === key);
    const type = member?.typeAnnotation?.typeAnnotation;
    const fallback = property.value.type === "AssignmentPattern" ? evaluate(property.value.right, globals) : undefined;
    const values = type?.type === "TSBooleanKeyword" ? [false, true]
      : type?.type === "TSUnionType" ? type.types.map(item => item.literal?.value) : [fallback];
    combinations = combinations.flatMap(props => [...new Set(values)].map(value => ({ ...props, [key]: value })));
  }
  return combinations;
}

export function parseContext(source, geometry, filename = "context.tsx") {
  const code = source.split(/^SUPER CRITICAL:/m)[0];
  const ast = parse(code, { sourceType: "module", plugins: ["jsx", "typescript"] });
  const globals = {};
  const functions = new Map();
  const aliases = new Map();
  const urls = new Set();
  let main;
  for (const item of ast.program.body) {
    const statement = item.type === "ExportDefaultDeclaration" ? item.declaration : item;
    if (statement.type === "VariableDeclaration") {
      for (const declaration of statement.declarations) {
        const value = evaluate(declaration.init, globals);
        globals[declaration.id.name] = value;
        if (typeof value === "string" && /\.(svg|png)$/.test(value)) {
          validateAssetUrl(value);
          urls.add(value);
        }
      }
    } else if (statement.type === "FunctionDeclaration") {
      functions.set(statement.id.name, statement);
      if (item.type === "ExportDefaultDeclaration") main = statement;
    } else if (statement.type === "TSTypeAliasDeclaration") aliases.set(statement.id.name, statement);
    else throw new Error(`${filename}: unsupported top-level syntax ${statement.type}`);
  }
  assert(main, `${filename}: missing default screen function`);
  const geometryIndex = walkGeometry(geometry);
  const slots = [];
  const componentEvidence = {};
  const claimedInstances = new Set();

  function render(expression, scope, context, output, depth = 0) {
    assert(depth < 80, `${filename}: component recursion limit`);
    if (!expression) return;
    if (expression.type === "JSXExpressionContainer") return render(expression.expression, scope, context, output, depth + 1);
    if (expression.type === "ConditionalExpression") return render(evaluate(expression.test, scope) ? expression.consequent : expression.alternate, scope, context, output, depth + 1);
    if (expression.type === "LogicalExpression") {
      if (expression.operator === "&&" && evaluate(expression.left, scope)) return render(expression.right, scope, context, output, depth + 1);
      return;
    }
    if (expression.type === "JSXFragment") {
      for (const child of expression.children) render(child, scope, context, output, depth + 1);
      return;
    }
    if (expression.type !== "JSXElement") return;
    const tag = expression.openingElement.name.name;
    const attrs = attributes(expression.openingElement, scope);
    if (functions.has(tag)) {
      const declaration = functions.get(tag);
      const bound = bindFunction(declaration, globals, attrs);
      const returned = returnExpression(declaration.body.body, bound);
      assert(returned, `${filename}: component ${tag} has no return`);
      let instance;
      if (!context.evidence) {
        const parent = geometryIndex.get(context.nodeId) || geometry;
        const candidates = (parent.ch || []).filter(child => child.t === "INSTANCE" && !claimedInstances.has(child.id));
        const dimensions = classDimensions(attrs.className);
        const matches = candidates.filter(child => (!dimensions.width || Math.abs(child.w - dimensions.width) < 0.1) && (!dimensions.height || Math.abs(child.h - dimensions.height) < 0.1));
        instance = (matches.length ? matches : candidates)[0];
        assert(instance, `${filename}: no actual geometry instance for ${tag} under ${parent.id}`);
        claimedInstances.add(instance.id);
      }
      render(returned.expression, returned.scope, { ...context, instance, componentRoot: true, component: tag, callClass: attrs.className }, output, depth + 1);
      return;
    }
    const sourceId = normalizeNodeId(attrs["data-node-id"] ?? attrs.id);
    let nodeId = sourceId ?? context.nodeId;
    let dimensions = sourceId ? classDimensions(attrs.className) : context.dimensions;
    if (context.componentRoot) {
      dimensions = classDimensions(context.callClass || attrs.className);
      if (context.instance) nodeId = context.instance.id;
    } else if (sourceId && context.instance && !context.evidence) {
      const descendants = walkGeometry(context.instance);
      const match = [...descendants.keys()].find(id => id === sourceId || id.endsWith(`;${sourceId}`));
      assert(match, `${filename}: cannot resolve master node ${sourceId} in instance ${context.instance.id}`);
      nodeId = match;
    }
    if (sourceId && !context.evidence) assert(geometryIndex.has(nodeId), `${filename}: node ${nodeId} missing from geometry`);
    const next = { ...context, nodeId, dimensions, componentRoot: false };
    if (tag === "img") {
      const url = attrs.src;
      assert(typeof url === "string", `${filename}: image source is not static`);
      validateAssetUrl(url);
      urls.add(url);
      assert(nodeId, `${filename}: image has no containing node ID at line ${expression.loc.start.line}`);
      const slot = geometryIndex.get(nodeId);
      const width = context.evidence ? dimensions?.width : slot?.w;
      const height = context.evidence ? dimensions?.height : slot?.h;
      output.push({ nodeId, width, height, url, line: expression.loc.start.line, component: context.component || null });
      return;
    }
    for (const child of expression.children) render(child, scope, next, output, depth + 1);
  }

  const returned = returnExpression(main.body.body, bindFunction(main, globals, {}));
  render(returned.expression, returned.scope, { nodeId: geometry.id }, slots);
  for (const [name, declaration] of functions) {
    if (declaration === main) continue;
    const variants = [];
    for (const props of variantProps(declaration, aliases, globals)) {
      const componentReturn = returnExpression(declaration.body.body, bindFunction(declaration, globals, props));
      if (!componentReturn) continue;
      const variantSlots = [];
      render(componentReturn.expression, componentReturn.scope, { evidence: true, componentRoot: true, component: name }, variantSlots);
      variants.push({ props, slots: variantSlots });
    }
    if (variants.some(variant => variant.slots.length)) componentEvidence[name] = { variants };
  }
  const seen = new Map();
  for (const slot of slots) {
    assert(Number.isFinite(slot.width) && slot.width >= 0 && Number.isFinite(slot.height) && slot.height >= 0, `${filename}: invalid geometry for image ${slot.nodeId}`);
    assert(!seen.has(slot.nodeId) || seen.get(slot.nodeId) === slot.url, `${filename}: multiple distinct images share slot ${slot.nodeId}`);
    seen.set(slot.nodeId, slot.url);
  }
  return { frameId: geometry.id, slots, urls: [...urls].sort(), components: componentEvidence };
}

export function svgDimensions(bytes) {
  const root = bytes.toString("utf8").match(/<svg\b[^>]*>/i)?.[0];
  assert(root, "Downloaded SVG has no root element");
  function dimension(name) {
    const value = root.match(new RegExp(`\\b${name}\\s*=\\s*["']([^"']+)["']`, "i"))?.[1];
    assert(value && /^\d+(?:\.\d+)?(?:px)?$/.test(value), `SVG must supply an absolute root ${name}: ${value}`);
    const number = Number.parseFloat(value);
    assert(number > 0 && number <= 10000);
    return number;
  }
  return { width: dimension("width"), height: dimension("height") };
}

function pngDimensions(bytes) {
  assert(bytes.length > 24 && bytes.subarray(0, 8).equals(Buffer.from([137, 80, 78, 71, 13, 10, 26, 10])), "Invalid PNG signature");
  const width = bytes.readUInt32BE(16);
  const height = bytes.readUInt32BE(20);
  assert(width > 0 && height > 0 && width <= 30000 && height <= 30000);
  return { width, height };
}

export function rasterizeAsset(bytes, extension) {
  if (extension === "png") {
    const { width, height } = pngDimensions(bytes);
    return { png: bytes, width, height, pixelWidth: width, pixelHeight: height, scale: 1 };
  }
  const { width, height } = svgDimensions(bytes);
  const rendered = new Resvg(bytes, { fitTo: { mode: "zoom", value: scale }, font: { loadSystemFonts: false } }).render();
  assert(Math.abs(rendered.width - width * scale) <= 1 && Math.abs(rendered.height - height * scale) <= 1, "SVG raster dimensions do not preserve its root size at 3x");
  return { png: rendered.asPng(), width, height, pixelWidth: rendered.width, pixelHeight: rendered.height, scale };
}

async function readManifest() {
  return JSON.parse(await fs.readFile(mapPath, "utf8")).catch;
}

async function collectContexts() {
  const contextsRoot = path.join(projectRoot, "design/contexts");
  const geometryRoot = path.join(projectRoot, "design/geometry");
  const files = (await fs.readdir(contextsRoot)).filter(file => file.endsWith(".tsx")).sort();
  const frames = new Map();
  for (const file of (await fs.readdir(geometryRoot)).filter(file => file.endsWith(".json")).sort()) {
    const geometry = JSON.parse(await fs.readFile(path.join(geometryRoot, file), "utf8"));
    frames.set(geometry.id, geometry);
  }
  const contexts = [];
  for (const file of files) {
    const source = await fs.readFile(path.join(contextsRoot, file), "utf8");
    const frameId = path.basename(file, ".tsx").replaceAll("_", ":");
    assert(frames.has(frameId), `Missing geometry for ${file}`);
    contexts.push({ file, sourceHash: hash(source), ...parseContext(source, frames.get(frameId), file) });
  }
  return { contexts, frames };
}

async function download(url, previous, refresh, offline) {
  const { extension } = validateAssetUrl(url);
  const existing = previous?.sources?.[url];
  if (!refresh && existing) {
    assert.match(existing.raw, /^design\/assets\/[a-f0-9]{64}\.(svg|png)$/);
    const bytes = await fs.readFile(path.join(projectRoot, existing.raw)).catch(error => {
      if (error.code !== "ENOENT") throw error;
      return null;
    });
    if (bytes && hash(bytes) === existing.sha256) return { bytes, extension, cached: true };
  }
  assert(!offline, `No valid cached raw asset for ${url}`);
  const temporary = path.join(rawRoot, `download_${hash(url)}.${extension}.part`);
  try {
    await runFile(process.platform === "win32" ? "curl.exe" : "curl", [
      "-f", "-L", "--silent", "--show-error", "--retry", "3", "--retry-delay", "1",
      "--connect-timeout", "20", "--max-time", "120", "--max-filesize", "52428800",
      "--proto", "=https", "--proto-redir", "=https", "--output", temporary, url
    ], { maxBuffer: 1024 * 1024, timeout: 135000, windowsHide: true });
    const bytes = await fs.readFile(temporary);
    assert(bytes.length > 0, `Empty asset response: ${url}`);
    return { bytes, extension, cached: false };
  } finally {
    await fs.unlink(temporary).catch(error => { if (error.code !== "ENOENT") throw error; });
  }
}

async function buildAssets({ refresh, offline }) {
  const { contexts, frames } = await collectContexts();
  const urls = [...new Set(contexts.flatMap(context => context.urls))].sort();
  const previous = await fs.readFile(mapPath, "utf8").then(JSON.parse).catch(error => {
    if (error.code !== "ENOENT") throw error;
    return {};
  });
  await fs.mkdir(rawRoot, { recursive: true });
  await fs.mkdir(drawableRoot, { recursive: true });
  const sources = {};
  const failures = [];
  const rawHashes = new Set();
  const resources = new Map();
  let cursor = 0;
  let completed = 0;
  let cached = 0;
  console.log(`Processing ${contexts.length} contexts, ${frames.size} geometry frames, ${urls.length} distinct Figma source URLs.`);
  async function worker() {
    while (cursor < urls.length) {
      const url = urls[cursor++];
      try {
        const downloaded = await download(url, previous, refresh, offline);
        const { bytes, extension } = downloaded;
        if (downloaded.cached) cached++;
        const sha256 = hash(bytes);
        const raw = `design/assets/${sha256}.${extension}`;
        const rendered = rasterizeAsset(bytes, extension);
        const pngSha256 = hash(rendered.png);
        const resource = `figma_${pngSha256}`;
        const drawable = `app/src/main/res/drawable-nodpi/${resource}.png`;
        await writeChanged(path.join(projectRoot, raw), bytes);
        await writeChanged(path.join(projectRoot, drawable), rendered.png);
        rawHashes.add(sha256);
        resources.set(resource, { drawable, pngSha256, pixelWidth: rendered.pixelWidth, pixelHeight: rendered.pixelHeight });
        sources[url] = { raw, sha256, resource, drawable, pngSha256, width: rendered.width, height: rendered.height, pixelWidth: rendered.pixelWidth, pixelHeight: rendered.pixelHeight, scale: rendered.scale };
      } catch (error) {
        failures.push({ url, error: error.message });
        console.error(`Asset failed: ${url}: ${error.message}`);
      }
      completed++;
      if (completed % 50 === 0 || completed === urls.length) console.log(`Assets processed: ${completed}/${urls.length}; failures: ${failures.length}.`);
    }
  }
  await Promise.all(Array.from({ length: Math.min(12, urls.length) }, () => worker()));
  if (failures.length) {
    throw new Error(`${failures.length} asset downloads or conversions failed. Existing assets-map.json was preserved.\n${JSON.stringify(failures, null, 2)}`);
  }
  function entry(slot) {
    const source = sources[slot.url];
    assert(source, `No resource for ${slot.url}`);
    return { resource: source.resource, width: slot.width ?? source.width, height: slot.height ?? source.height, url: slot.url };
  }
  const screens = Object.fromEntries([...frames.keys()].map(frameId => [frameId, {}]));
  const callsites = {};
  const components = {};
  const contextHashes = {};
  for (const context of contexts) {
    contextHashes[context.frameId] = context.sourceHash;
    callsites[context.frameId] = context.slots.map(slot => ({ nodeId: slot.nodeId, file: `design/contexts/${context.file}`, line: slot.line, component: slot.component }));
    for (const slot of context.slots) screens[context.frameId][slot.nodeId] = entry(slot);
    for (const [name, evidence] of Object.entries(context.components)) {
      components[`${context.frameId}/${name}`] = { variants: evidence.variants.map(variant => ({ props: variant.props, slots: Object.fromEntries(variant.slots.map(slot => [slot.nodeId, entry(slot)])) })) };
    }
  }
  const summary = { contexts: contexts.length, geometryFrames: frames.size, sourceUrls: urls.length, rawFiles: rawHashes.size, resources: resources.size, mappedSlots: Object.values(screens).reduce((total, nodes) => total + Object.keys(nodes).length, 0), componentDefinitions: Object.keys(components).length, failures: 0 };
  const manifest = ordered({ schemaVersion: 1, scale, screens, sources, components, callsites, contextHashes, summary });
  await writeChanged(mapPath, `${JSON.stringify(manifest, null, 2)}\n`);
  console.log(JSON.stringify({ ...summary, downloaded: urls.length - cached, cached, map: mapPath }, null, 2));
  return manifest;
}

async function verifyAssets() {
  const manifest = JSON.parse(await fs.readFile(mapPath, "utf8"));
  const { contexts, frames } = await collectContexts();
  assert.deepEqual(Object.keys(manifest.screens).sort(), [...frames.keys()].sort());
  const expectedUrls = [...new Set(contexts.flatMap(context => context.urls))].sort();
  assert.deepEqual(Object.keys(manifest.sources).sort(), expectedUrls);
  let slots = 0;
  for (const context of contexts) {
    assert.equal(manifest.contextHashes[context.frameId], context.sourceHash, `Context changed: ${context.file}`);
    assert.deepEqual(Object.keys(manifest.screens[context.frameId]).sort(), [...new Set(context.slots.map(slot => slot.nodeId))].sort());
    for (const slot of context.slots) {
      const mapped = manifest.screens[context.frameId][slot.nodeId];
      assert.equal(mapped.width, slot.width);
      assert.equal(mapped.height, slot.height);
      assert.equal(mapped.resource, manifest.sources[slot.url].resource);
      assert.equal(mapped.url, slot.url);
      slots++;
    }
  }
  const verifiedRaw = new Set();
  const verifiedDrawables = new Set();
  for (const [url, source] of Object.entries(manifest.sources)) {
    validateAssetUrl(url);
    assert.match(source.raw, /^design\/assets\/[a-f0-9]{64}\.(svg|png)$/);
    assert.match(source.drawable, /^app\/src\/main\/res\/drawable-nodpi\/figma_[a-f0-9]{64}\.png$/);
    assert.equal(path.basename(source.drawable, ".png"), source.resource);
    if (!verifiedRaw.has(source.raw)) {
      const bytes = await fs.readFile(path.join(projectRoot, source.raw));
      assert.equal(hash(bytes), source.sha256);
      const rendered = rasterizeAsset(bytes, validateAssetUrl(url).extension);
      assert.equal(hash(rendered.png), source.pngSha256);
      assert.equal(rendered.pixelWidth, source.pixelWidth);
      assert.equal(rendered.pixelHeight, source.pixelHeight);
      verifiedRaw.add(source.raw);
    }
    if (!verifiedDrawables.has(source.drawable)) {
      const png = await fs.readFile(path.join(projectRoot, source.drawable));
      assert.equal(hash(png), source.pngSha256);
      assert.deepEqual(pngDimensions(png), { width: source.pixelWidth, height: source.pixelHeight });
      verifiedDrawables.add(source.drawable);
    }
  }
  console.log(JSON.stringify({ verification: "PASS", contexts: contexts.length, frames: frames.size, slots, sourceUrls: expectedUrls.length, rawFiles: verifiedRaw.size, resources: verifiedDrawables.size, failures: 0 }, null, 2));
}

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const args = new Set(process.argv.slice(2));
  const allowed = ["--verify", "--refresh", "--offline"];
  assert([...args].every(argument => allowed.includes(argument)), `Usage: node tools/fetch-assets.mjs [${allowed.join(" | ")}]`);
  try {
    if (args.has("--verify")) await verifyAssets();
    else {
      await buildAssets({ refresh: args.has("--refresh"), offline: args.has("--offline") });
      await verifyAssets();
    }
  } catch (error) {
    console.error(error.stack || error.message);
    process.exitCode = 1;
  }
}
