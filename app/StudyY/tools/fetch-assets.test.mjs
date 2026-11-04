import assert from "node:assert/strict";
import test from "node:test";
import { parseContext, rasterizeAsset, svgDimensions, validateAssetUrl } from "./fetch-assets.mjs";

const prefix = "https://www.figma.com/api/mcp/asset/example";

test("nested wrappers use the nearest containing node, never the preceding sibling", () => {
  const source = `
    const assetPathPrefix = "${prefix}";
    const imgStar = \`\${assetPathPrefix}/star.svg\`;
    export default function Screen() {
      return <div data-node-id="1:1"><div data-node-id="1:2"><p data-node-id="1:3">label</p><div><img src={imgStar} /></div></div></div>;
    }
  `;
  const geometry = { id: "1:1", w: 393, h: 852, ch: [{ id: "1:2", w: 24, h: 18, ch: [{ id: "1:3", w: 100, h: 20 }] }] };
  const parsed = parseContext(source, geometry);
  assert.deepEqual(parsed.slots.map(({ nodeId, width, height, url }) => ({ nodeId, width, height, url })), [
    { nodeId: "1:2", width: 24, height: 18, url: `${prefix}/star.svg` }
  ]);
});

test("Eye and Checkbox resolve actual instance IDs and conditional states", () => {
  const source = `
    const assetPathPrefix = "${prefix}";
    const imgClosed = \`\${assetPathPrefix}/closed.svg\`;
    const imgOpen = \`\${assetPathPrefix}/open.svg\`;
    const imgChecked = \`\${assetPathPrefix}/checked.svg\`;
    type EyeProps = { className?: string; state?: boolean };
    function Eye({ className, state = false }: EyeProps) {
      const isState = state;
      return <button className={className || "size-[24px]"} id={isState ? "node-9_2" : "node-9_1"}><img src={isState ? imgOpen : imgClosed} /></button>;
    }
    type CheckProps = { className?: string; checked?: boolean };
    function Checkbox({ className, checked = false }: CheckProps) {
      const isChecked = checked;
      return <button className={className || "size-[18px]"} id={isChecked ? "node-9_4" : "node-9_3"}>{isChecked && <img src={imgChecked} />}</button>;
    }
    export default function Screen() {
      return <div data-node-id="1:1"><div data-node-id="1:2"><Eye className="size-[24px]" /></div><div data-node-id="1:4"><Checkbox /><Checkbox checked /></div></div>;
    }
  `;
  const geometry = { id: "1:1", w: 393, h: 852, ch: [
    { id: "1:2", w: 345, h: 48, ch: [{ id: "1:3", t: "INSTANCE", w: 24, h: 24 }] },
    { id: "1:4", w: 100, h: 24, ch: [{ id: "1:5", t: "INSTANCE", w: 18, h: 18 }, { id: "1:6", t: "INSTANCE", w: 18, h: 18 }] }
  ] };
  const parsed = parseContext(source, geometry);
  assert.deepEqual(parsed.slots.map(slot => [slot.nodeId, slot.url]), [["1:3", `${prefix}/closed.svg`], ["1:6", `${prefix}/checked.svg`]]);
  assert.equal(parsed.urls.length, 3);
  assert.equal(parsed.components.Eye.variants[1].slots[0].url, `${prefix}/open.svg`);
  assert.equal(parsed.components.Checkbox.variants[0].slots.length, 0);
});

test("component master descendants resolve to instance-qualified geometry IDs", () => {
  const source = `
    const assetPathPrefix = "${prefix}";
    const imgShare = \`\${assetPathPrefix}/share.svg\`;
    function Card({ className }) { return <div data-node-id="9:1"><div data-node-id="9:2"><div><img src={imgShare} /></div></div></div>; }
    export default function Screen() { return <div data-node-id="1:1"><Card /></div>; }
  `;
  const geometry = { id: "1:1", w: 393, h: 852, ch: [{ id: "1:2", t: "INSTANCE", w: 100, h: 100, ch: [{ id: "I1:2;9:2", w: 32, h: 24 }] }] };
  assert.equal(parseContext(source, geometry).slots[0].nodeId, "I1:2;9:2");
});

test("SVG rasterization preserves root aspect and dimensions at three times", () => {
  const source = Buffer.from('<svg xmlns="http://www.w3.org/2000/svg" width="20" height="10" viewBox="0 0 20 10"><rect width="20" height="10" fill="#6158ef"/></svg>');
  assert.deepEqual(svgDimensions(source), { width: 20, height: 10 });
  const result = rasterizeAsset(source, "svg");
  assert.equal(result.pixelWidth, 60);
  assert.equal(result.pixelHeight, 30);
  assert.deepEqual(rasterizeAsset(result.png, "png").png, result.png);
});

test("asset sources reject protocols, hosts, or extensions outside Figma static assets", () => {
  assert.equal(validateAssetUrl(`${prefix}/star.svg`).extension, "svg");
  for (const url of ["file:///secret.png", "http://www.figma.com/api/mcp/asset/a/b.svg", "https://example.com/icon.svg", `${prefix}/code.js`, `${prefix}/../star.svg`]) {
    assert.throws(() => validateAssetUrl(url));
  }
});
