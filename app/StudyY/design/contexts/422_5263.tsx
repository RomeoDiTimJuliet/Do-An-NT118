const assetPathPrefix = "https://www.figma.com/api/mcp/asset/0344d158-37ea-4399-91e8-3d5f6c24f720";
const imgIconChevronLeft = `${assetPathPrefix}/6d664.svg`;

type ComponentTuyChnLpLiProps = {
  className?: string;
  state?: "Default" | "Hằng ngày" | "Hằng tuần";
};

function ComponentTuyChnLpLi({ className, state = "Default" }: ComponentTuyChnLpLiProps) {
  const isHngNgay = state === "Hằng ngày";
  const isHngTun = state === "Hằng tuần";
  return (
    <div className={className || "h-[191px] relative w-[345px]"} id={isHngTun ? "node-422_5240" : isHngNgay ? "node-422_5217" : "node-422_5194"}>
      <button className={`absolute block cursor-pointer h-[26px] left-0 overflow-clip rounded-[13px] top-0 w-[106px] ${isHngNgay ? "bg-[#edebff]" : "bg-white"}`} id={isHngTun ? "node-422_5241" : isHngNgay ? "node-422_5218" : "node-422_5195"} data-name="Tag / Hằng ngày">
        <p className={`[word-break:break-word] absolute font-["Roboto:Medium"] font-medium leading-[normal] left-[27px] text-[11px] text-left top-[7px] whitespace-nowrap ${isHngNgay ? "text-[#6158ef]" : "text-[#5f6b84]"}`} id={isHngTun ? "node-422_5242" : isHngNgay ? "node-422_5219" : "node-422_5196"} style={{ fontVariationSettings: '"wdth" 100' }}>
          Hằng ngày
        </p>
      </button>
      <button className={`absolute block cursor-pointer h-[26px] left-[116px] overflow-clip rounded-[13px] top-0 w-[114px] ${isHngTun ? "bg-[#edebff]" : "bg-white"}`} id={isHngTun ? "node-422_5243" : isHngNgay ? "node-422_5220" : "node-422_5197"} data-name="Tag / Hằng tuần">
        <p className={`[word-break:break-word] absolute font-["Roboto:Medium"] font-medium leading-[normal] left-[32px] text-[11px] text-left top-[7px] whitespace-nowrap ${isHngTun ? "text-[#6158ef]" : "text-[#5f6b84]"}`} id={isHngTun ? "node-422_5244" : isHngNgay ? "node-422_5221" : "node-422_5198"} style={{ fontVariationSettings: '"wdth" 100' }}>
          Hằng tuần
        </p>
      </button>
      <div className="absolute bg-white h-[26px] left-[239px] overflow-clip rounded-[13px] top-0 w-[106px]" id={isHngTun ? "node-422_5245" : isHngNgay ? "node-422_5222" : "node-422_5199"} data-name="Tag / Tùy chọn">
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[31px] text-[#5f6b84] text-[11px] top-[7px] whitespace-nowrap" id={isHngTun ? "node-422_5246" : isHngNgay ? "node-422_5223" : "node-422_5200"} style={{ fontVariationSettings: '"wdth" 100' }}>
          Tùy chọn
        </p>
      </div>
      <div className="absolute bg-white border border-[#e4e8f1] border-solid h-[135px] left-0 overflow-clip rounded-[16px] top-[40px] w-[345px]" id={isHngTun ? "node-422_5247" : isHngNgay ? "node-422_5224" : "node-422_5201"} data-name="Week">
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[15px] text-[#18233c] text-[13px] top-[14px] whitespace-nowrap" id={isHngTun ? "node-422_5248" : isHngNgay ? "node-422_5225" : "node-422_5202"} style={{ fontVariationSettings: '"wdth" 100' }}>
          Chọn các ngày lặp
        </p>
        <div className={`absolute h-[26px] left-[11px] overflow-clip rounded-[13px] top-[60px] w-[41px] ${isHngNgay ? "bg-[#edebff]" : "bg-[#f6f8fc]"}`} id={isHngTun ? "node-422_5249" : isHngNgay ? "node-422_5226" : "node-422_5203"} data-name="Tag / T2">
          <p className={`[word-break:break-word] absolute font-["Roboto:Medium"] font-medium leading-[normal] left-[14px] text-[11px] top-[7px] whitespace-nowrap ${isHngNgay ? "text-[#6158ef]" : "text-[#5f6b84]"}`} id={isHngTun ? "node-422_5250" : isHngNgay ? "node-422_5227" : "node-422_5204"} style={{ fontVariationSettings: '"wdth" 100' }}>
            T2
          </p>
        </div>
        <div className={`absolute h-[26px] left-[57px] overflow-clip rounded-[13px] top-[60px] w-[41px] ${isHngNgay ? "bg-[#edebff]" : "bg-[#f6f8fc]"}`} id={isHngTun ? "node-422_5251" : isHngNgay ? "node-422_5228" : "node-422_5205"} data-name="Tag / T3">
          <p className={`[word-break:break-word] absolute font-["Roboto:Medium"] font-medium leading-[normal] left-[14px] text-[11px] top-[7px] whitespace-nowrap ${isHngNgay ? "text-[#6158ef]" : "text-[#5f6b84]"}`} id={isHngTun ? "node-422_5252" : isHngNgay ? "node-422_5229" : "node-422_5206"} style={{ fontVariationSettings: '"wdth" 100' }}>
            T3
          </p>
        </div>
        <div className={`absolute h-[26px] left-[103px] overflow-clip rounded-[13px] top-[60px] w-[41px] ${isHngNgay ? "bg-[#edebff]" : "bg-[#f6f8fc]"}`} id={isHngTun ? "node-422_5253" : isHngNgay ? "node-422_5230" : "node-422_5207"} data-name="Tag / T4">
          <p className={`[word-break:break-word] absolute font-["Roboto:Medium"] font-medium leading-[normal] left-[14px] text-[11px] top-[7px] whitespace-nowrap ${isHngNgay ? "text-[#6158ef]" : "text-[#5f6b84]"}`} id={isHngTun ? "node-422_5254" : isHngNgay ? "node-422_5231" : "node-422_5208"} style={{ fontVariationSettings: '"wdth" 100' }}>
            T4
          </p>
        </div>
        <div className={`absolute h-[26px] left-[149px] overflow-clip rounded-[13px] top-[60px] w-[41px] ${isHngNgay ? "bg-[#edebff]" : "bg-[#f6f8fc]"}`} id={isHngTun ? "node-422_5255" : isHngNgay ? "node-422_5232" : "node-422_5209"} data-name="Tag / T5">
          <p className={`[word-break:break-word] absolute font-["Roboto:Medium"] font-medium leading-[normal] left-[14px] text-[11px] top-[7px] whitespace-nowrap ${isHngNgay ? "text-[#6158ef]" : "text-[#5f6b84]"}`} id={isHngTun ? "node-422_5256" : isHngNgay ? "node-422_5233" : "node-422_5210"} style={{ fontVariationSettings: '"wdth" 100' }}>
            T5
          </p>
        </div>
        <div className={`absolute h-[26px] left-[195px] overflow-clip rounded-[13px] top-[60px] w-[41px] ${isHngNgay ? "bg-[#edebff]" : "bg-[#f6f8fc]"}`} id={isHngTun ? "node-422_5257" : isHngNgay ? "node-422_5234" : "node-422_5211"} data-name="Tag / T6">
          <p className={`[word-break:break-word] absolute font-["Roboto:Medium"] font-medium leading-[normal] left-[14px] text-[11px] top-[7px] whitespace-nowrap ${isHngNgay ? "text-[#6158ef]" : "text-[#5f6b84]"}`} id={isHngTun ? "node-422_5258" : isHngNgay ? "node-422_5235" : "node-422_5212"} style={{ fontVariationSettings: '"wdth" 100' }}>
            T6
          </p>
        </div>
        <div className={`absolute h-[26px] left-[241px] overflow-clip rounded-[13px] top-[60px] w-[41px] ${isHngNgay ? "bg-[#edebff]" : "bg-[#f6f8fc]"}`} id={isHngTun ? "node-422_5259" : isHngNgay ? "node-422_5236" : "node-422_5213"} data-name="Tag / T7">
          <p className={`[word-break:break-word] absolute font-["Roboto:Medium"] font-medium leading-[normal] left-[14px] text-[11px] top-[7px] whitespace-nowrap ${isHngNgay ? "text-[#6158ef]" : "text-[#5f6b84]"}`} id={isHngTun ? "node-422_5260" : isHngNgay ? "node-422_5237" : "node-422_5214"} style={{ fontVariationSettings: '"wdth" 100' }}>
            T7
          </p>
        </div>
        <div className={`absolute h-[26px] left-[287px] overflow-clip rounded-[13px] top-[60px] w-[41px] ${isHngNgay ? "bg-[#edebff]" : "bg-[#f6f8fc]"}`} id={isHngTun ? "node-422_5261" : isHngNgay ? "node-422_5238" : "node-422_5215"} data-name="Tag / CN">
          <p className={`[word-break:break-word] absolute font-["Roboto:Medium"] font-medium leading-[normal] left-[13px] text-[11px] top-[7px] whitespace-nowrap ${isHngNgay ? "text-[#6158ef]" : "text-[#5f6b84]"}`} id={isHngTun ? "node-422_5262" : isHngNgay ? "node-422_5239" : "node-422_5216"} style={{ fontVariationSettings: '"wdth" 100' }}>
            CN
          </p>
        </div>
      </div>
    </div>
  );
}

export default function Screen706LpTheoLchCalendar() {
  return (
    <div className="bg-[#f6f8fc] overflow-clip relative rounded-[27px] size-full" data-node-id="422:5263" data-name="SCREEN 7 | 06 • Lặp theo lịch (Calendar)">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#18233c] text-[13px] top-[10px] w-[60px]" data-node-id="422:5264" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <div className="absolute left-[28px] size-[20px] top-[56px]" data-node-id="422:5265" data-name="Icon / chevron-left">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronLeft} />
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[61px] text-[#18233c] text-[21px] top-[53px] w-[296px]" data-node-id="422:5267" style={{ fontVariationSettings: '"wdth" 100' }}>
        Lặp lại sự kiện
      </p>
      <div className="absolute bg-[rgba(255,255,255,0)] h-[260px] left-[24px] overflow-clip top-[448px] w-[345px]" data-node-id="422:5268" data-name="Time Picker Container">
        <div className="[word-break:break-word] absolute bg-[#f7f7fa] h-[159.231px] leading-[normal] left-0 overflow-clip rounded-[10.615px] top-[28px] w-[345px] whitespace-nowrap" data-node-id="422:5269" data-name="Scroll Wheel Time Picker">
          <p className="absolute font-['Roboto:Regular'] font-normal left-[33.17px] text-[#a6a6a6] text-[21.231px] top-[15.92px]" data-node-id="422:5270" style={{ fontVariationSettings: '"wdth" 100' }}>
            23
          </p>
          <p className="absolute font-['Roboto:Bold'] font-bold left-[29.19px] text-[#1a1a1a] text-[37.154px] top-[55.73px]" data-node-id="422:5271" style={{ fontVariationSettings: '"wdth" 100' }}>
            00
          </p>
          <p className="absolute font-['Roboto:Regular'] font-normal left-[80.94px] text-[#737373] text-[18.577px] top-[69px]" data-node-id="422:5272" style={{ fontVariationSettings: '"wdth" 100' }}>
            H
          </p>
          <p className="absolute font-['Roboto:Regular'] font-normal left-[33.17px] text-[#a6a6a6] text-[21.231px] top-[114.12px]" data-node-id="422:5273" style={{ fontVariationSettings: '"wdth" 100' }}>
            01
          </p>
          <p className="absolute font-['Roboto:Regular'] font-normal left-[145.96px] text-[#a6a6a6] text-[21.231px] top-[15.92px]" data-node-id="422:5274" style={{ fontVariationSettings: '"wdth" 100' }}>
            09
          </p>
          <p className="absolute font-['Roboto:Bold'] font-bold left-[141.98px] text-[#1a1a1a] text-[37.154px] top-[55.73px]" data-node-id="422:5275" style={{ fontVariationSettings: '"wdth" 100' }}>
            10
          </p>
          <p className="absolute font-['Roboto:Regular'] font-normal left-[193.73px] text-[#737373] text-[18.577px] top-[69px]" data-node-id="422:5276" style={{ fontVariationSettings: '"wdth" 100' }}>
            M
          </p>
          <p className="absolute font-['Roboto:Regular'] font-normal left-[145.96px] text-[#a6a6a6] text-[21.231px] top-[114.12px]" data-node-id="422:5277" style={{ fontVariationSettings: '"wdth" 100' }}>
            11
          </p>
          <p className="absolute font-['Roboto:Regular'] font-normal left-[258.75px] text-[#a6a6a6] text-[21.231px] top-[15.92px]" data-node-id="422:5278" style={{ fontVariationSettings: '"wdth" 100' }}>
            29
          </p>
          <p className="absolute font-['Roboto:Bold'] font-bold left-[254.77px] text-[#1a1a1a] text-[37.154px] top-[55.73px]" data-node-id="422:5279" style={{ fontVariationSettings: '"wdth" 100' }}>
            30
          </p>
          <p className="absolute font-['Roboto:Regular'] font-normal left-[306.52px] text-[#737373] text-[18.577px] top-[69px]" data-node-id="422:5280" style={{ fontVariationSettings: '"wdth" 100' }}>
            S
          </p>
          <p className="absolute font-['Roboto:Regular'] font-normal left-[258.75px] text-[#a6a6a6] text-[21.231px] top-[114.12px]" data-node-id="422:5281" style={{ fontVariationSettings: '"wdth" 100' }}>
            31
          </p>
        </div>
      </div>
      <div className="absolute bg-[#6158ef] h-[48px] left-[24px] rounded-[14px] top-[705px] w-[345px]" data-node-id="422:5282" data-name="CTA / Lưu tùy chọn" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[196.5px] text-[14px] text-center text-white top-[719.5px] w-[333px]" data-node-id="422:5283" style={{ fontVariationSettings: '"wdth" 100' }}>
        Lưu tùy chọn
      </p>
      <button className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer left-[13px] size-[48px] top-[44.5px]" data-node-id="422:5284" data-name="PROTOTYPE / Back về module" />
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[24px] text-[#1a1a1a] text-[16px] top-[422px] whitespace-nowrap" data-node-id="422:5285" style={{ fontVariationSettings: '"wdth" 100' }}>
        Điều chỉnh thời gian
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[94px] w-[345px]" data-node-id="422:5286" style={{ fontVariationSettings: '"wdth" 100' }}>
        Chọn các ngày muốn lặp và có thể điều chỉnh lại thời gian
      </p>
      <ComponentTuyChnLpLi className="absolute h-[191px] left-[24px] top-[179px] w-[345px]" />
      <div className="absolute h-[26px] left-[24px] overflow-clip top-[179px] w-[345px]" data-node-id="422:5288" data-name="Repeat Tabs">
        <div className="absolute bg-white h-[26px] left-0 overflow-clip rounded-[13px] top-0 w-[106px]" data-node-id="422:5289" data-name="Tag / Hằng ngày">
          <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[27px] text-[#5f6b84] text-[11px] top-[7px] whitespace-nowrap" data-node-id="422:5290" style={{ fontVariationSettings: '"wdth" 100' }}>
            Hằng ngày
          </p>
        </div>
        <div className="absolute bg-white h-[26px] left-[116px] overflow-clip rounded-[13px] top-0 w-[114px]" data-node-id="422:5291" data-name="Tag / Hằng tuần">
          <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[32px] text-[#5f6b84] text-[11px] top-[7px] whitespace-nowrap" data-node-id="422:5292" style={{ fontVariationSettings: '"wdth" 100' }}>
            Hằng tuần
          </p>
        </div>
        <div className="absolute bg-[#edebff] h-[26px] left-[239px] overflow-clip rounded-[13px] top-0 w-[106px]" data-node-id="422:5293" data-name="Tag / Tùy chọn">
          <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[31px] text-[#6158ef] text-[11px] top-[7px] whitespace-nowrap" data-node-id="422:5294" style={{ fontVariationSettings: '"wdth" 100' }}>
            Tùy chọn
          </p>
        </div>
      </div>
      <div className="absolute bg-white border border-[#e4e8f1] border-solid h-[195px] left-[24px] overflow-clip rounded-[16px] top-[215px] w-[345px]" data-node-id="422:5295" data-name="Calendar / Mini">
        <div className="absolute bg-[#f2f1ff] h-[24px] left-[15px] overflow-clip rounded-[12px] top-[11px] w-[130px]" data-node-id="422:5296" data-name="Tag / Tháng 10, 2026">
          <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[27px] text-[#6158ef] text-[11px] top-[6px] whitespace-nowrap" data-node-id="422:5297" style={{ fontVariationSettings: '"wdth" 100' }}>
            Tháng 10, 2026
          </p>
        </div>
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[17px] text-[#5f6b84] text-[11px] top-[43px] whitespace-nowrap" data-node-id="422:5298" style={{ fontVariationSettings: '"wdth" 100' }}>
          T2
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[63px] text-[#5f6b84] text-[11px] top-[43px] whitespace-nowrap" data-node-id="422:5299" style={{ fontVariationSettings: '"wdth" 100' }}>
          T3
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[109px] text-[#5f6b84] text-[11px] top-[43px] whitespace-nowrap" data-node-id="422:5300" style={{ fontVariationSettings: '"wdth" 100' }}>
          T4
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[155px] text-[#5f6b84] text-[11px] top-[43px] whitespace-nowrap" data-node-id="422:5301" style={{ fontVariationSettings: '"wdth" 100' }}>
          T5
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[201px] text-[#5f6b84] text-[11px] top-[43px] whitespace-nowrap" data-node-id="422:5302" style={{ fontVariationSettings: '"wdth" 100' }}>
          T6
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[247px] text-[#5f6b84] text-[11px] top-[43px] whitespace-nowrap" data-node-id="422:5303" style={{ fontVariationSettings: '"wdth" 100' }}>
          T7
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[293px] text-[#5f6b84] text-[11px] top-[43px] whitespace-nowrap" data-node-id="422:5304" style={{ fontVariationSettings: '"wdth" 100' }}>
          CN
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[155px] text-[#1a243d] text-[11px] top-[65px] whitespace-nowrap" data-node-id="422:5305" style={{ fontVariationSettings: '"wdth" 100' }}>
          1
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[201px] text-[#1a243d] text-[11px] top-[65px] whitespace-nowrap" data-node-id="422:5306" style={{ fontVariationSettings: '"wdth" 100' }}>
          2
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[247px] text-[#1a243d] text-[11px] top-[65px] whitespace-nowrap" data-node-id="422:5307" style={{ fontVariationSettings: '"wdth" 100' }}>
          3
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[293px] text-[#1a243d] text-[11px] top-[65px] whitespace-nowrap" data-node-id="422:5308" style={{ fontVariationSettings: '"wdth" 100' }}>
          4
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[17px] text-[#1a243d] text-[11px] top-[90px] whitespace-nowrap" data-node-id="422:5309" style={{ fontVariationSettings: '"wdth" 100' }}>
          5
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[63px] text-[#1a243d] text-[11px] top-[90px] whitespace-nowrap" data-node-id="422:5310" style={{ fontVariationSettings: '"wdth" 100' }}>
          6
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[109px] text-[#1a243d] text-[11px] top-[90px] whitespace-nowrap" data-node-id="422:5311" style={{ fontVariationSettings: '"wdth" 100' }}>
          7
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[155px] text-[#1a243d] text-[11px] top-[90px] whitespace-nowrap" data-node-id="422:5312" style={{ fontVariationSettings: '"wdth" 100' }}>
          8
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[201px] text-[#1a243d] text-[11px] top-[90px] whitespace-nowrap" data-node-id="422:5313" style={{ fontVariationSettings: '"wdth" 100' }}>
          9
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[247px] text-[#1a243d] text-[11px] top-[90px] whitespace-nowrap" data-node-id="422:5314" style={{ fontVariationSettings: '"wdth" 100' }}>
          10
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[293px] text-[#1a243d] text-[11px] top-[90px] whitespace-nowrap" data-node-id="422:5315" style={{ fontVariationSettings: '"wdth" 100' }}>
          11
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[17px] text-[#1a243d] text-[11px] top-[115px] whitespace-nowrap" data-node-id="422:5316" style={{ fontVariationSettings: '"wdth" 100' }}>
          12
        </p>
        <div className="absolute bg-[#07f] h-[24px] left-[57px] rounded-[8px] top-[112px] w-[28px]" data-node-id="422:5317" data-name="Day selected" />
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[63px] text-[11px] text-white top-[115px] whitespace-nowrap" data-node-id="422:5318" style={{ fontVariationSettings: '"wdth" 100' }}>
          13
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[109px] text-[#1a243d] text-[11px] top-[115px] whitespace-nowrap" data-node-id="422:5319" style={{ fontVariationSettings: '"wdth" 100' }}>
          14
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[155px] text-[#1a243d] text-[11px] top-[115px] whitespace-nowrap" data-node-id="422:5320" style={{ fontVariationSettings: '"wdth" 100' }}>
          15
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[201px] text-[#1a243d] text-[11px] top-[115px] whitespace-nowrap" data-node-id="422:5321" style={{ fontVariationSettings: '"wdth" 100' }}>
          16
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[247px] text-[#1a243d] text-[11px] top-[115px] whitespace-nowrap" data-node-id="422:5322" style={{ fontVariationSettings: '"wdth" 100' }}>
          17
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[293px] text-[#1a243d] text-[11px] top-[115px] whitespace-nowrap" data-node-id="422:5323" style={{ fontVariationSettings: '"wdth" 100' }}>
          18
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[17px] text-[#1a243d] text-[11px] top-[140px] whitespace-nowrap" data-node-id="422:5324" style={{ fontVariationSettings: '"wdth" 100' }}>
          19
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[63px] text-[#1a243d] text-[11px] top-[140px] whitespace-nowrap" data-node-id="422:5325" style={{ fontVariationSettings: '"wdth" 100' }}>
          20
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[109px] text-[#1a243d] text-[11px] top-[140px] whitespace-nowrap" data-node-id="422:5326" style={{ fontVariationSettings: '"wdth" 100' }}>
          21
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[155px] text-[#1a243d] text-[11px] top-[140px] whitespace-nowrap" data-node-id="422:5327" style={{ fontVariationSettings: '"wdth" 100' }}>
          22
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[201px] text-[#1a243d] text-[11px] top-[140px] whitespace-nowrap" data-node-id="422:5328" style={{ fontVariationSettings: '"wdth" 100' }}>
          23
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[247px] text-[#1a243d] text-[11px] top-[140px] whitespace-nowrap" data-node-id="422:5329" style={{ fontVariationSettings: '"wdth" 100' }}>
          24
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[293px] text-[#1a243d] text-[11px] top-[140px] whitespace-nowrap" data-node-id="422:5330" style={{ fontVariationSettings: '"wdth" 100' }}>
          25
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[17px] text-[#1a243d] text-[11px] top-[165px] whitespace-nowrap" data-node-id="422:5331" style={{ fontVariationSettings: '"wdth" 100' }}>
          26
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[63px] text-[#1a243d] text-[11px] top-[165px] whitespace-nowrap" data-node-id="422:5332" style={{ fontVariationSettings: '"wdth" 100' }}>
          27
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[109px] text-[#1a243d] text-[11px] top-[165px] whitespace-nowrap" data-node-id="422:5333" style={{ fontVariationSettings: '"wdth" 100' }}>
          28
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[155px] text-[#1a243d] text-[11px] top-[165px] whitespace-nowrap" data-node-id="422:5334" style={{ fontVariationSettings: '"wdth" 100' }}>
          29
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[201px] text-[#1a243d] text-[11px] top-[165px] whitespace-nowrap" data-node-id="422:5335" style={{ fontVariationSettings: '"wdth" 100' }}>
          30
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[247px] text-[#1a243d] text-[11px] top-[165px] whitespace-nowrap" data-node-id="422:5336" style={{ fontVariationSettings: '"wdth" 100' }}>
          31
        </p>
      </div>
    </div>
  );
}
SUPER CRITICAL: The generated React+Tailwind code MUST be converted to match the target project's technology stack and styling system.
1. Analyze the target codebase to identify: technology stack, styling approach, component patterns, and design tokens
2. Convert React syntax to the target framework/library
3. Transform all Tailwind classes to the target styling system while preserving exact visual design
4. Follow the project's existing patterns and conventions
DO NOT install any Tailwind as a dependency unless the user instructs you to do so.

Node ids have been added to the code as data attributes, e.g. `data-node-id="1:2"`.
The generated code contains image and SVG URL constants, e.g. const image = `${assetPathPrefix}/<asset file name>`, where assetPathPrefix is declared once at the top of the code and every asset URL interpolates it. These URLs are temporary download sources and expire after 7 days. Download each asset into the project with curl -L, then replace its URL in the generated code with a reference to the downloaded asset. Never use the temporary URLs as runtime image sources.
